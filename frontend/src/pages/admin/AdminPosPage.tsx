import { useEffect, useMemo, useRef, useState, type KeyboardEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  Award,
  Banknote,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  CreditCard,
  ExternalLink,
  FileDown,
  Minus,
  Plus,
  Printer,
  QrCode,
  Receipt,
  RefreshCw,
  Search,
  ShoppingBag,
  Store,
  Tag,
  Trash2,
  UserCheck,
  X,
} from 'lucide-react'
import { CenterModal } from '../../components/CenterModal'
import { adminCatalogApi } from '../../lib/adminCatalogApi'
import { branchApi } from '../../lib/branchApi'
import { catalogApi } from '../../lib/catalogApi'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import {
  downloadOrderInvoicePdf,
  printOrderInvoice,
  type InvoiceCashDetails,
} from '../../lib/invoicePdf'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import { voucherApi } from '../../lib/voucherApi'
import {
  MEMBERSHIP_TIER_BADGE_CLASSES,
  type PosCustomerLookupResponse,
} from '../../types/auth'
import { formatVnd, type AdminProductResponse, type ProductVariantResponse } from '../../types/catalog'
import {
  getCommerceErrorMessage,
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  type OrderDetailResponse,
  type PosCheckoutResponse,
} from '../../types/commerce'
import type { VoucherResponse } from '../../types/voucher'

interface PosCartLine {
  productId: number
  productName: string
  variantId: number
  variantName: string
  sku: string
  unitPrice: number
  stockQty: number
  quantity: number
  imageUrl: string | null
}

interface PosDraftBill {
  id: string
  label: string
  cartLines: PosCartLine[]
  customerName: string
  customerPhone: string
  selectedMember: PosCustomerLookupResponse | null
  voucherCode: string
  note: string
  paymentMethod: 'CASH' | 'PAYOS'
  cashReceivedInput: string
}

const POS_DRAFTS_STORAGE_KEY = 'mochipet_pos_drafts_v1'
const MAX_POS_BILLS = 4

function createEmptyDraftBill(id: string, label: string): PosDraftBill {
  return {
    id,
    label,
    cartLines: [],
    customerName: '',
    customerPhone: '',
    selectedMember: null,
    voucherCode: '',
    note: '',
    paymentMethod: 'CASH',
    cashReceivedInput: '',
  }
}

function loadSavedDraftBills(): { bills: PosDraftBill[]; activeBillId: string } {
  const fallback = {
    bills: [createEmptyDraftBill('bill-1', 'Đơn 1')],
    activeBillId: 'bill-1',
  }
  if (typeof window === 'undefined') {
    return fallback
  }
  try {
    const raw = window.localStorage.getItem(POS_DRAFTS_STORAGE_KEY)
    if (!raw) return fallback
    const parsed = JSON.parse(raw) as { bills?: PosDraftBill[]; activeBillId?: string }
    if (!Array.isArray(parsed.bills) || parsed.bills.length === 0) {
      return fallback
    }
    const validBills = parsed.bills.slice(0, MAX_POS_BILLS).map((b, idx) => ({
      ...createEmptyDraftBill(b.id || `bill-${idx + 1}`, b.label || `Đơn ${idx + 1}`),
      ...b,
      cartLines: Array.isArray(b.cartLines) ? b.cartLines : [],
    }))
    const activeExists = validBills.some((b) => b.id === parsed.activeBillId)
    return {
      bills: validBills,
      activeBillId: activeExists ? (parsed.activeBillId as string) : validBills[0].id,
    }
  } catch {
    return fallback
  }
}

function computeVoucherDiscount(voucher: VoucherResponse | null, subtotal: number): number {
  if (!voucher || subtotal <= 0) {
    return 0
  }
  if (voucher.minOrderAmount != null && subtotal < voucher.minOrderAmount) {
    return 0
  }
  let discount = 0
  if (voucher.discountType === 'PERCENT') {
    discount = Math.floor((subtotal * voucher.discountValue) / 100)
    if (voucher.maxDiscountAmount != null && discount > voucher.maxDiscountAmount) {
      discount = voucher.maxDiscountAmount
    }
  } else {
    discount = voucher.discountValue
  }
  return Math.max(0, Math.min(subtotal, discount))
}

/**
 * Counter Point-of-Sale (POS) workspace for SALES and ADMIN staff to ring up walk-in customers
 * with either immediate CASH or bank transfer (PAYOS / VietQR).
 */
export function AdminPosPage() {
  const queryClient = useQueryClient()
  const searchInputRef = useRef<HTMLInputElement | null>(null)

  const [initialDrafts] = useState(loadSavedDraftBills)
  const [bills, setBills] = useState<PosDraftBill[]>(initialDrafts.bills)
  const [activeBillId, setActiveBillId] = useState<string>(initialDrafts.activeBillId)

  const activeBill = useMemo(
    () => bills.find((b) => b.id === activeBillId) ?? bills[0],
    [bills, activeBillId],
  )

  const cartLines = activeBill.cartLines
  const customerName = activeBill.customerName
  const customerPhone = activeBill.customerPhone
  const selectedMember = activeBill.selectedMember
  const voucherCode = activeBill.voucherCode
  const note = activeBill.note
  const paymentMethod = activeBill.paymentMethod
  const cashReceivedInput = activeBill.cashReceivedInput

  const updateActiveBill = (
    updater: Partial<PosDraftBill> | ((prev: PosDraftBill) => PosDraftBill),
  ) => {
    setBills((prev) =>
      prev.map((bill) => {
        if (bill.id !== activeBill.id) return bill
        return typeof updater === 'function' ? updater(bill) : { ...bill, ...updater }
      }),
    )
  }

  const setCartLines = (
    next: PosCartLine[] | ((prev: PosCartLine[]) => PosCartLine[]),
  ) => {
    updateActiveBill((bill) => ({
      ...bill,
      cartLines: typeof next === 'function' ? next(bill.cartLines) : next,
    }))
  }

  const setCustomerName = (value: string) => updateActiveBill({ customerName: value })
  const setCustomerPhone = (value: string) => updateActiveBill({ customerPhone: value })
  const setSelectedMember = (value: PosCustomerLookupResponse | null) =>
    updateActiveBill({ selectedMember: value })
  const setVoucherCode = (value: string) => updateActiveBill({ voucherCode: value })
  const setNote = (value: string) => updateActiveBill({ note: value })
  const setPaymentMethod = (value: 'CASH' | 'PAYOS') =>
    updateActiveBill({ paymentMethod: value })
  const setCashReceivedInput = (value: string) =>
    updateActiveBill({ cashReceivedInput: value })

  const [searchText, setSearchText] = useState('')
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | ''>('')
  const [memberSearchOpen, setMemberSearchOpen] = useState(false)
  const [debouncedPhoneQuery, setDebouncedPhoneQuery] = useState('')
  const [branchId, setBranchId] = useState<number | ''>('')
  const [extraOptionsOpen, setExtraOptionsOpen] = useState(false)

  const [pendingTransfer, setPendingTransfer] = useState<PosCheckoutResponse | null>(null)
  const [pendingTransferModalOpen, setPendingTransferModalOpen] = useState(false)
  const [completedReceipt, setCompletedReceipt] = useState<OrderDetailResponse | null>(null)
  const [completedCashMeta, setCompletedCashMeta] = useState<InvoiceCashDetails | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  useEffect(() => {
    try {
      window.localStorage.setItem(
        POS_DRAFTS_STORAGE_KEY,
        JSON.stringify({ bills, activeBillId: activeBill.id }),
      )
    } catch {
      // Ignore storage quota errors
    }
  }, [bills, activeBill.id])

  const addBillTab = () => {
    if (bills.length >= MAX_POS_BILLS) return
    const usedNumbers = new Set(
      bills.map((b) => {
        const match = /(\d+)$/.exec(b.label)
        return match ? Number(match[1]) : 0
      }),
    )
    let nextNum = 1
    while (usedNumbers.has(nextNum)) {
      nextNum += 1
    }
    const nextBill = createEmptyDraftBill(`bill-${Date.now()}-${nextNum}`, `Đơn ${nextNum}`)
    setBills((prev) => [...prev, nextBill])
    setActiveBillId(nextBill.id)
    setMemberSearchOpen(false)
  }

  const closeBillTab = (billId: string) => {
    if (bills.length <= 1) return
    setBills((prev) => {
      const idx = prev.findIndex((b) => b.id === billId)
      const nextBills = prev.filter((b) => b.id !== billId)
      if (billId === activeBill.id && nextBills.length > 0) {
        const fallbackIdx = Math.max(0, idx - 1)
        setActiveBillId(nextBills[fallbackIdx].id)
      }
      return nextBills
    })
    setMemberSearchOpen(false)
  }

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: catalogApi.listCategories,
  })

  const productsQuery = useQuery({
    queryKey: ['admin', 'pos', 'products'],
    queryFn: () => adminCatalogApi.listProducts({ status: 'ACTIVE', page: 0, size: 100 }),
  })

  const branchesQuery = useQuery({
    queryKey: ['branches', 'public'],
    queryFn: branchApi.listPublicBranches,
  })

  const vouchersQuery = useQuery({
    queryKey: ['vouchers', 'available'],
    queryFn: voucherApi.listAvailableVouchers,
  })

  useEffect(() => {
    const trimmed = customerPhone.trim()
    if (selectedMember || trimmed.length < 2) {
      setDebouncedPhoneQuery('')
      return
    }
    const timer = window.setTimeout(() => {
      setDebouncedPhoneQuery(trimmed)
    }, 180)
    return () => window.clearTimeout(timer)
  }, [customerPhone, selectedMember])

  const memberSuggestionsQuery = useQuery({
    queryKey: ['admin', 'pos', 'customers', debouncedPhoneQuery],
    queryFn: () => orderApi.searchPosCustomers(debouncedPhoneQuery),
    enabled: debouncedPhoneQuery.length >= 2 && !selectedMember,
  })
  const memberSuggestions = memberSuggestionsQuery.data ?? []

  useEffect(() => {
    const branches = branchesQuery.data ?? []
    if (branches.length > 0 && branchId === '') {
      const hq = branches.find((b) => b.isHeadquarters) ?? branches[0]
      setBranchId(hq.id)
    }
  }, [branchesQuery.data, branchId])

  const products = productsQuery.data?.items ?? []
  const categories = categoriesQuery.data ?? []
  const branches = branchesQuery.data ?? []
  const availableVouchers = (vouchersQuery.data ?? []).filter(
    (v) => (v.voucherScope ?? 'ORDER') === 'ORDER',
  )

  const filteredProducts = useMemo(() => {
    const q = searchText.trim().toLowerCase()
    return products.filter((product) => {
      if (selectedCategoryId !== '' && product.categoryId !== selectedCategoryId) {
        return false
      }
      if (!q) {
        return true
      }
      if (product.name.toLowerCase().includes(q)) {
        return true
      }
      return product.variants.some(
        (v) =>
          v.name.toLowerCase().includes(q) ||
          v.sku.toLowerCase().includes(q),
      )
    })
  }, [products, searchText, selectedCategoryId])

  const subtotal = useMemo(
    () => cartLines.reduce((sum, line) => sum + line.unitPrice * line.quantity, 0),
    [cartLines],
  )

  const matchedVoucher = useMemo(() => {
    const normalized = voucherCode.trim().toUpperCase()
    if (!normalized) return null
    return availableVouchers.find((v) => v.code.toUpperCase() === normalized) ?? null
  }, [availableVouchers, voucherCode])

  const memberDiscount = useMemo(() => {
    if (!selectedMember || selectedMember.discountPercent <= 0 || subtotal <= 0) {
      return 0
    }
    return Math.floor((subtotal * selectedMember.discountPercent) / 100)
  }, [selectedMember, subtotal])

  const estimatedDiscount = useMemo(
    () => computeVoucherDiscount(matchedVoucher, subtotal),
    [matchedVoucher, subtotal],
  )

  const totalDue = Math.max(0, subtotal - memberDiscount - estimatedDiscount)
  const cashReceivedAmount = useMemo(() => {
    const digits = cashReceivedInput.replace(/[^\d]/g, '')
    return digits ? Number(digits) : 0
  }, [cashReceivedInput])
  const changeAmount = paymentMethod === 'CASH' ? cashReceivedAmount - totalDue : 0

  const invalidatePosQueries = () => {
    void queryClient.invalidateQueries({ queryKey: ['admin', 'pos', 'products'] })
    void queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] })
    void queryClient.invalidateQueries({ queryKey: ['admin', 'inventory'] })
    void queryClient.invalidateQueries({ queryKey: ['vouchers', 'available'] })
    void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
  }

  const checkoutMutation = useMutation({
    mutationFn: () =>
      orderApi.createPosOrder({
        items: cartLines.map((line) => ({
          variantId: line.variantId,
          quantity: line.quantity,
        })),
        paymentMethod,
        customerName: customerName.trim() || undefined,
        customerPhone: customerPhone.trim() || undefined,
        customerId: selectedMember?.id ?? null,
        branchId: branchId === '' ? undefined : Number(branchId),
        voucherCode: voucherCode.trim() || undefined,
        note: note.trim() || undefined,
      }),
    onSuccess: (res) => {
      const paidCashSnapshot: InvoiceCashDetails | null =
        paymentMethod === 'CASH' && cashReceivedAmount > 0
          ? { cashReceived: cashReceivedAmount, changeAmount: Math.max(0, changeAmount) }
          : null

      invalidatePosQueries()
      setActionErr(null)
      updateActiveBill((bill) => ({
        ...createEmptyDraftBill(bill.id, bill.label),
      }))
      setMemberSearchOpen(false)
      setExtraOptionsOpen(false)

      if (res.order.status === 'COMPLETED') {
        setPendingTransfer(null)
        setPendingTransferModalOpen(false)
        setCompletedCashMeta(paidCashSnapshot)
        setCompletedReceipt(res.order)
        setActionMsg(
          `Đã hoàn tất đơn bán tại quầy ${res.order.code} (${PAYMENT_METHOD_LABELS[res.order.paymentMethod]} · ${formatVnd(res.order.total)}).`,
        )
      } else {
        setCompletedReceipt(null)
        setCompletedCashMeta(null)
        setPendingTransfer(res)
        setPendingTransferModalOpen(true)
        setActionMsg(
          `Đã tạo đơn chờ chuyển khoản ${res.order.code}. Vui lòng cho khách quét mã hoặc xác nhận sau khi nhận được tiền.`,
        )
      }
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể tạo hóa đơn tại quầy. Vui lòng kiểm tra lại.'),
      )
    },
  })

  const confirmTransferMutation = useMutation({
    mutationFn: (code: string) => orderApi.confirmPosBankTransfer(code),
    onSuccess: (updated) => {
      invalidatePosQueries()
      setPendingTransfer(null)
      setPendingTransferModalOpen(false)
      setCompletedReceipt(updated)
      setActionErr(null)
      setActionMsg(
        `Đã xác nhận chuyển khoản cho đơn ${updated.code} (${formatVnd(updated.total)}).`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể xác nhận thanh toán chuyển khoản.'),
      )
    },
  })

  const cancelTransferMutation = useMutation({
    mutationFn: (code: string) => orderApi.cancelPosOrder(code),
    onSuccess: (cancelled) => {
      invalidatePosQueries()
      setPendingTransfer(null)
      setPendingTransferModalOpen(false)
      setActionErr(null)
      setActionMsg(
        `Đã hủy đơn chờ thanh toán ${cancelled.code} và hoàn trả tồn kho.`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể hủy đơn chờ chuyển khoản.'))
    },
  })

  const checkPayosStatusMutation = useMutation({
    mutationFn: async (transfer: PosCheckoutResponse) => {
      if (transfer.payosLinkAvailable && transfer.txnRef) {
        const payment = await paymentApi.getPaymentByTxnRef(transfer.txnRef)
        if (payment.status === 'SUCCESS') {
          return orderApi.getAdminOrder(transfer.order.code)
        }
      }
      return orderApi.getAdminOrder(transfer.order.code)
    },
    onSuccess: (order) => {
      if (order.status === 'COMPLETED' && order.paymentStatus === 'PAID') {
        invalidatePosQueries()
        setPendingTransfer(null)
        setPendingTransferModalOpen(false)
        setCompletedReceipt(order)
        setActionErr(null)
        setActionMsg(`PayOS đã xác nhận thanh toán cho đơn ${order.code}.`)
      } else {
        setActionMsg(`Đơn ${order.code} vẫn đang ở trạng thái: ${ORDER_STATUS_LABELS[order.status]}.`)
      }
    },
    onError: (err) => {
      setActionErr(getCommerceErrorMessage(err, 'Không thể kiểm tra trạng thái PayOS.'))
    },
  })

  // Auto-poll PayOS payment status while a live PayOS QR link is active on the counter.
  useEffect(() => {
    if (!pendingTransfer || !pendingTransfer.payosLinkAvailable || !pendingTransfer.txnRef) {
      return
    }
    const timer = window.setInterval(() => {
      void paymentApi
        .getPaymentByTxnRef(pendingTransfer.txnRef!)
        .then(async (payment) => {
          if (payment.status === 'SUCCESS') {
            const latestOrder = await orderApi.getAdminOrder(pendingTransfer.order.code)
            invalidatePosQueries()
            setPendingTransfer(null)
            setPendingTransferModalOpen(false)
            setCompletedReceipt(latestOrder)
            setActionErr(null)
            setActionMsg(`PayOS đã nhận thanh toán thành công cho đơn ${latestOrder.code}.`)
          }
        })
        .catch(() => {
          // Ignore transient polling errors
        })
    }, 4000)

    return () => window.clearInterval(timer)
  }, [pendingTransfer])

  const addVariantToBill = (product: AdminProductResponse, variant: ProductVariantResponse) => {
    if (variant.stockQty <= 0) {
      return
    }
    setActionErr(null)
    setCartLines((prev) => {
      const existing = prev.find((line) => line.variantId === variant.id)
      if (existing) {
        if (existing.quantity >= variant.stockQty) {
          setActionErr(`Phân loại ${variant.sku} chỉ còn ${variant.stockQty} sản phẩm trong kho.`)
          return prev
        }
        return prev.map((line) =>
          line.variantId === variant.id
            ? { ...line, quantity: line.quantity + 1 }
            : line,
        )
      }
      return [
        ...prev,
        {
          productId: product.id,
          productName: product.name,
          variantId: variant.id,
          variantName: variant.name,
          sku: variant.sku,
          unitPrice: variant.price,
          stockQty: variant.stockQty,
          quantity: 1,
          imageUrl: product.thumbnailUrl ?? product.images?.[0]?.url ?? null,
        },
      ]
    })
  }

  const updateLineQuantity = (variantId: number, nextQty: number) => {
    if (nextQty <= 0) {
      setCartLines((prev) => prev.filter((l) => l.variantId !== variantId))
      return
    }
    setCartLines((prev) =>
      prev.map((line) => {
        if (line.variantId !== variantId) return line
        const clamped = Math.min(nextQty, line.stockQty)
        return { ...line, quantity: clamped }
      }),
    )
  }

  const handleSearchKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
    if (e.key !== 'Enter') return
    const q = searchText.trim().toLowerCase()
    if (!q) return

    for (const product of products) {
      const exactSku = product.variants.find((v) => v.sku.trim().toLowerCase() === q)
      if (exactSku) {
        e.preventDefault()
        if (exactSku.stockQty <= 0) {
          setActionErr(`SKU ${exactSku.sku} hiện đã hết hàng.`)
          return
        }
        addVariantToBill(product, exactSku)
        setSearchText('')
        return
      }
    }

    if (filteredProducts.length === 1 && filteredProducts[0].variants.length === 1) {
      const onlyProduct = filteredProducts[0]
      const onlyVariant = onlyProduct.variants[0]
      e.preventDefault()
      if (onlyVariant.stockQty <= 0) {
        setActionErr(`Sản phẩm ${onlyProduct.name} hiện đã hết hàng.`)
        return
      }
      addVariantToBill(onlyProduct, onlyVariant)
      setSearchText('')
    }
  }

  // Keyboard shortcuts for cashier speed: F2 or '/' focuses search, F9 submits active bill.
  useEffect(() => {
    const onWindowKeyDown = (e: globalThis.KeyboardEvent) => {
      if (e.key === 'F2') {
        e.preventDefault()
        searchInputRef.current?.focus()
        searchInputRef.current?.select()
        return
      }
      if (e.key === '/') {
        const target = e.target as HTMLElement | null
        const tag = target?.tagName?.toLowerCase()
        const isTyping =
          tag === 'input' ||
          tag === 'textarea' ||
          tag === 'select' ||
          Boolean(target?.isContentEditable)
        if (!isTyping) {
          e.preventDefault()
          searchInputRef.current?.focus()
        }
        return
      }
      if (e.key === 'F9') {
        if (cartLines.length > 0 && !checkoutMutation.isPending && !pendingTransferModalOpen && !completedReceipt) {
          e.preventDefault()
          checkoutMutation.mutate()
        }
      }
    }

    window.addEventListener('keydown', onWindowKeyDown)
    return () => window.removeEventListener('keydown', onWindowKeyDown)
  }, [cartLines.length, checkoutMutation, pendingTransferModalOpen, completedReceipt])

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Store className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Bán hàng tại quầy (POS)</h1>
            <p className="text-sm text-[#4A636C]">
              Tạo hóa đơn nhanh cho khách đến cửa hàng, thu tiền mặt hoặc chuyển khoản VietQR
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Link
            to="/admin/bookings"
            className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
          >
            <CreditCard className="h-4 w-4 text-[var(--color-primary)]" />
            <span>Thu tiền Spa 70%</span>
          </Link>
          <Link
            to="/admin/orders"
            className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
          >
            <Receipt className="h-4 w-4 text-[var(--color-primary)]" />
            <span>Lịch sử đơn hàng</span>
          </Link>
        </div>
      </div>

      {actionErr && (
        <div
          role="alert"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <div className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{actionErr}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo lỗi"
            onClick={() => setActionErr(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {actionMsg && (
        <div
          role="status"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface)] p-4 text-sm font-medium text-[#12303A]"
        >
          <div className="flex items-start gap-2">
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
            <span>{actionMsg}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo"
            onClick={() => setActionMsg(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {/* Compact reopen bar if pending transfer modal was minimized */}
      {pendingTransfer && !pendingTransferModalOpen && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#0B6B6A]/35 bg-[#F2FBF9] px-4 py-3 text-xs">
          <div className="flex items-center gap-2 text-[#12303A]">
            <QrCode className="h-4 w-4 text-[var(--color-primary)]" />
            <span>
              Đang chờ chuyển khoản đơn{' '}
              <strong className="font-mono">{pendingTransfer.order.code}</strong> ·{' '}
              <strong className="text-[var(--color-primary)]">
                {formatVnd(pendingTransfer.order.total)}
              </strong>
            </span>
          </div>
          <button
            type="button"
            onClick={() => setPendingTransferModalOpen(true)}
            className="rounded-xl bg-[var(--color-primary)] px-3 py-1.5 font-semibold text-white"
          >
            Mở lại bảng chuyển khoản
          </button>
        </div>
      )}

      {/* Pending Bank Transfer Counter Modal */}
      <CenterModal
        open={Boolean(pendingTransfer && pendingTransferModalOpen)}
        onClose={() => setPendingTransferModalOpen(false)}
        title={
          pendingTransfer ? (
            <span className="flex items-center gap-2">
              <QrCode className="h-5 w-5 text-[var(--color-primary)]" />
              <span>
                Chờ chuyển khoản đơn{' '}
                <span className="font-mono">{pendingTransfer.order.code}</span>
              </span>
            </span>
          ) : (
            ''
          )
        }
        subtitle={
          pendingTransfer ? (
            <span>
              Số tiền cần thu:{' '}
              <strong className="text-[var(--color-primary)]">
                {formatVnd(pendingTransfer.order.total)}
              </strong>{' '}
              · Nội dung CK:{' '}
              <strong className="font-mono text-[#12303A]">
                MochiPet {pendingTransfer.order.code}
              </strong>
            </span>
          ) : undefined
        }
        closeLabel="Thu gọn"
        maxWidthClassName="max-w-2xl"
      >
        {pendingTransfer && (
          <section
            aria-label="Thanh toán chuyển khoản tại quầy"
            className="rounded-2xl border border-[#0B6B6A]/25 bg-[#F2FBF9] p-4 space-y-4"
          >
            <div className="flex flex-wrap items-center gap-2">
              {pendingTransfer.payosLinkAvailable && pendingTransfer.paymentUrl && (
                <a
                  href={pendingTransfer.paymentUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="btn-press inline-flex h-10 items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                >
                  <span>Mở cổng QR PayOS</span>
                  <ExternalLink className="h-3.5 w-3.5" />
                </a>
              )}

              {pendingTransfer.payosLinkAvailable && (
                <button
                  type="button"
                  disabled={checkPayosStatusMutation.isPending}
                  onClick={() => checkPayosStatusMutation.mutate(pendingTransfer)}
                  className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)] disabled:opacity-50"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  <span>Kiểm tra PayOS</span>
                </button>
              )}

              <button
                type="button"
                disabled={confirmTransferMutation.isPending}
                onClick={() => confirmTransferMutation.mutate(pendingTransfer.order.code)}
                className="btn-press inline-flex h-10 items-center gap-1.5 rounded-xl bg-[#047857] px-4 text-xs font-semibold text-white disabled:opacity-50"
              >
                <CheckCircle2 className="h-4 w-4" />
                <span>
                  {confirmTransferMutation.isPending
                    ? 'Đang xác nhận...'
                    : 'Xác nhận đã nhận chuyển khoản'}
                </span>
              </button>

              <button
                type="button"
                disabled={cancelTransferMutation.isPending}
                onClick={() => cancelTransferMutation.mutate(pendingTransfer.order.code)}
                className="inline-flex h-10 items-center rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-3.5 text-xs font-semibold text-[#9A3412] disabled:opacity-50"
              >
                Hủy đơn
              </button>
            </div>
          </section>
        )}
      </CenterModal>

      {/* Completed Receipt Modal */}
      <CenterModal
        open={Boolean(completedReceipt)}
        onClose={() => {
          setCompletedReceipt(null)
          setCompletedCashMeta(null)
        }}
        title={
          completedReceipt ? (
            <span className="flex items-center gap-2 text-[#047857]">
              <Receipt className="h-5 w-5" />
              <span>
                Hóa đơn <span className="font-mono">{completedReceipt.code}</span> đã hoàn tất
              </span>
            </span>
          ) : (
            ''
          )
        }
        headerActions={
          completedReceipt ? (
            <>
              <button
                type="button"
                onClick={() => printOrderInvoice(completedReceipt, completedCashMeta ?? undefined)}
                className="inline-flex h-9 items-center gap-1.5 rounded-xl bg-[#047857] px-3.5 text-xs font-semibold text-white hover:bg-[#065F46]"
              >
                <Printer className="h-3.5 w-3.5" />
                <span>In hóa đơn</span>
              </button>
              <button
                type="button"
                onClick={() =>
                  downloadOrderInvoicePdf(completedReceipt, completedCashMeta ?? undefined)
                }
                className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#047857]/35 bg-white px-3.5 text-xs font-semibold text-[#047857] hover:bg-[#D1FAE5]"
              >
                <FileDown className="h-3.5 w-3.5" />
                <span>Tải PDF</span>
              </button>
            </>
          ) : undefined
        }
        closeLabel="Đóng biên nhận"
        maxWidthClassName="max-w-2xl"
      >
        {completedReceipt && (
          <section
            aria-label="Hóa đơn vừa thanh toán"
            className="rounded-2xl border border-[#047857]/25 bg-[#ECFDF5] p-4 space-y-3"
          >
            <div className="grid gap-3 rounded-2xl bg-white p-4 text-xs sm:grid-cols-2">
              <div>
                <span className="text-[#4A636C]">Mã hóa đơn: </span>
                <strong className="font-mono text-[#12303A]">{completedReceipt.code}</strong>
              </div>
              <div>
                <span className="text-[#4A636C]">Khách hàng: </span>
                <strong className="text-[#12303A]">
                  {completedReceipt.receiverName} ({completedReceipt.receiverPhone})
                </strong>
              </div>
              <div>
                <span className="text-[#4A636C]">Hình thức: </span>
                <strong className="text-[#12303A]">
                  {PAYMENT_METHOD_LABELS[completedReceipt.paymentMethod]}
                </strong>
              </div>
              <div>
                <span className="text-[#4A636C]">Tổng đã thu: </span>
                <strong className="text-[#047857]">{formatVnd(completedReceipt.total)}</strong>
              </div>
            </div>
            {completedReceipt.items.length > 0 && (
              <div className="rounded-2xl bg-white p-4 text-xs space-y-2">
                <p className="font-bold text-[#12303A]">
                  Chi tiết mặt hàng ({completedReceipt.items.length})
                </p>
                <div className="divide-y divide-[#12303A]/8">
                  {completedReceipt.items.map((item) => (
                    <div key={item.id} className="flex items-center justify-between gap-2 py-1.5">
                      <span className="text-[#12303A]">
                        {item.productName} ({item.variantName}) × <strong>{item.quantity}</strong>
                      </span>
                      <span className="font-semibold text-[#12303A]">
                        {formatVnd(item.lineTotal)}
                      </span>
                    </div>
                  ))}
                </div>
                {completedCashMeta?.cashReceived ? (
                  <div className="flex flex-wrap justify-between gap-2 border-t border-[#12303A]/10 pt-2 text-[#4A636C]">
                    <span>
                      Khách đưa:{' '}
                      <strong className="text-[#12303A]">
                        {formatVnd(completedCashMeta.cashReceived)}
                      </strong>
                    </span>
                    <span>
                      Tiền thối lại:{' '}
                      <strong className="text-[#047857]">
                        {formatVnd(completedCashMeta.changeAmount ?? 0)}
                      </strong>
                    </span>
                  </div>
                ) : null}
              </div>
            )}
          </section>
        )}
      </CenterModal>

      {/* Main 2-column POS Layout */}
      <div className="grid gap-6 lg:grid-cols-12">
        {/* Left: Product Picker */}
        <section className="space-y-4 lg:col-span-7">
          <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-3">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
              <input
                ref={searchInputRef}
                type="search"
                aria-label="Tìm sản phẩm bán tại quầy"
                value={searchText}
                onChange={(e) => setSearchText(e.target.value)}
                onKeyDown={handleSearchKeyDown}
                placeholder="Tìm sản phẩm theo tên hoặc quét mã SKU (F2 · Enter để thêm nhanh)..."
                className="h-10 w-full rounded-xl border border-[#12303A]/15 pr-3 pl-9 text-sm"
              />
            </div>

            <div className="flex flex-wrap gap-1.5">
              <button
                type="button"
                onClick={() => setSelectedCategoryId('')}
                className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                  selectedCategoryId === ''
                    ? 'bg-[#12303A] text-white'
                    : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
                }`}
              >
                Tất cả
              </button>
              {categories.map((cat) => (
                <button
                  key={cat.id}
                  type="button"
                  onClick={() => setSelectedCategoryId(cat.id)}
                  className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors ${
                    selectedCategoryId === cat.id
                      ? 'bg-[#12303A] text-white'
                      : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
                  }`}
                >
                  {cat.name}
                </button>
              ))}
            </div>
          </div>

          {productsQuery.isLoading ? (
            <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
              Đang tải danh sách sản phẩm...
            </div>
          ) : productsQuery.isError ? (
            <div role="alert" className="rounded-2xl bg-[#FFF0EB] p-4 text-sm text-[#9A3412]">
              {getCommerceErrorMessage(productsQuery.error, 'Không thể tải danh sách sản phẩm.')}
            </div>
          ) : filteredProducts.length === 0 ? (
            <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-10 text-center text-sm font-semibold text-[#4A636C]">
              Không tìm thấy sản phẩm phù hợp.
            </div>
          ) : (
            <div className="grid gap-3 sm:grid-cols-2">
              {filteredProducts.map((product) => {
                const thumb = product.thumbnailUrl ?? product.images?.[0]?.url ?? null
                const singleVariant = product.variants.length === 1 ? product.variants[0] : null
                return (
                  <article
                    key={product.id}
                    className="flex flex-col justify-between rounded-2xl border border-[#12303A]/10 bg-white p-4 shadow-xs space-y-3"
                  >
                    <div
                      onClick={() => {
                        if (singleVariant && singleVariant.stockQty > 0) {
                          addVariantToBill(product, singleVariant)
                        }
                      }}
                      className={`flex items-start gap-3 ${
                        singleVariant && singleVariant.stockQty > 0
                          ? 'cursor-pointer rounded-xl p-1 -m-1 transition-colors hover:bg-[var(--color-surface)]/50'
                          : ''
                      }`}
                    >
                      {thumb ? (
                        <img
                          src={optimizeCloudinaryImageUrl(thumb, 160) ?? thumb}
                          alt={product.name}
                          width={56}
                          height={56}
                          loading="lazy"
                          decoding="async"
                          className="h-14 w-14 shrink-0 rounded-xl object-cover border border-[#12303A]/10"
                        />
                      ) : (
                        <span className="inline-flex h-14 w-14 shrink-0 items-center justify-center rounded-xl bg-[var(--color-surface)] text-[var(--color-primary)]">
                          <ShoppingBag className="h-6 w-6" />
                        </span>
                      )}
                      <div className="min-w-0 flex-1">
                        <p className="text-[11px] font-semibold uppercase tracking-wide text-[#4A636C]">
                          {product.categoryName}
                        </p>
                        <h2 className="line-clamp-2 text-sm font-bold text-[#12303A]">
                          {product.name}
                        </h2>
                      </div>
                    </div>

                    <div className="space-y-1.5">
                      {product.variants.map((variant) => {
                        const inBillQty =
                          cartLines.find((l) => l.variantId === variant.id)?.quantity ?? 0
                        const outOfStock = variant.stockQty <= 0 || inBillQty >= variant.stockQty
                        return (
                          <button
                            key={variant.id}
                            type="button"
                            disabled={outOfStock}
                            onClick={() => addVariantToBill(product, variant)}
                            className="flex w-full items-center justify-between gap-2 rounded-xl border border-[#12303A]/12 bg-[#FAFCFC] px-3 py-2 text-left text-xs transition-colors hover:border-[var(--color-primary)] hover:bg-[var(--color-surface)] disabled:cursor-not-allowed disabled:opacity-50"
                          >
                            <div className="min-w-0">
                              <p className="truncate font-semibold text-[#12303A]">
                                {variant.name}
                              </p>
                              <p className="font-mono text-[11px] text-[#4A636C]">
                                {variant.sku} · Kho: {variant.stockQty}
                                {inBillQty > 0 ? ` (Đã chọn ${inBillQty})` : ''}
                              </p>
                            </div>
                            <span className="shrink-0 font-bold text-[var(--color-primary)]">
                              {formatVnd(variant.price)}
                            </span>
                          </button>
                        )
                      })}
                    </div>
                  </article>
                )
              })}
            </div>
          )}
        </section>

        {/* Right: Counter Checkout Bill */}
        <aside className="lg:col-span-5">
          <div className="rounded-3xl border border-[#12303A]/12 bg-white p-4 shadow-xs space-y-3 lg:sticky lg:top-20 lg:flex lg:max-h-[calc(100vh-6rem)] lg:flex-col lg:space-y-0 lg:gap-3">
            {/* Header + Hold Bill Tabs */}
            <div className="shrink-0 space-y-2.5 border-b border-[#12303A]/10 pb-2.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Receipt className="h-5 w-5 text-[var(--color-primary)]" />
                  <h2 className="text-base font-bold text-[#12303A]">Hóa đơn tại quầy</h2>
                </div>
                {cartLines.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setCartLines([])}
                    className="text-xs font-semibold text-[#9A3412] hover:underline"
                  >
                    Xóa hết
                  </button>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-1.5" role="tablist" aria-label="Danh sách hóa đơn đang mở">
                {bills.map((bill) => {
                  const isActive = bill.id === activeBill.id
                  const itemCount = bill.cartLines.reduce((sum, l) => sum + l.quantity, 0)
                  return (
                    <div
                      key={bill.id}
                      className={`inline-flex items-center rounded-xl border text-xs font-semibold transition-colors ${
                        isActive
                          ? 'border-[var(--color-primary)] bg-[var(--color-surface)] text-[var(--color-primary)]'
                          : 'border-[#12303A]/12 bg-[#FAFCFC] text-[#4A636C] hover:text-[#12303A]'
                      }`}
                    >
                      <button
                        type="button"
                        role="tab"
                        aria-selected={isActive}
                        onClick={() => {
                          setActiveBillId(bill.id)
                          setMemberSearchOpen(false)
                        }}
                        className="px-2.5 py-1"
                      >
                        {bill.label}
                        {itemCount > 0 ? ` (${itemCount})` : ''}
                      </button>
                      {bills.length > 1 && (
                        <button
                          type="button"
                          aria-label={`Đóng ${bill.label}`}
                          onClick={() => closeBillTab(bill.id)}
                          className="pr-1.5 text-[#4A636C] hover:text-[#9A3412]"
                        >
                          <X className="h-3 w-3" />
                        </button>
                      )}
                    </div>
                  )
                })}

                {bills.length < MAX_POS_BILLS && (
                  <button
                    type="button"
                    onClick={addBillTab}
                    className="inline-flex items-center gap-1 rounded-xl border border-dashed border-[#12303A]/20 px-2.5 py-1 text-xs font-semibold text-[#4A636C] hover:border-[var(--color-primary)] hover:text-[var(--color-primary)]"
                  >
                    <Plus className="h-3 w-3" />
                    <span>Thêm đơn</span>
                  </button>
                )}
              </div>
            </div>

            {/* Scrollable middle: Cart lines, Customer lookup & Collapsible extras */}
            <div className="min-h-0 flex-1 space-y-3 overflow-y-auto pr-0.5">
              {/* Cart Lines */}
              {cartLines.length === 0 ? (
                <div className="rounded-2xl border border-dashed border-[#12303A]/18 bg-[#FAFCFC] p-5 text-center text-xs font-medium text-[#4A636C]">
                  Chọn sản phẩm bên trái hoặc quét mã SKU rồi nhấn Enter.
                </div>
              ) : (
                <div className="divide-y divide-[#12303A]/10">
                  {cartLines.map((line) => (
                    <div key={line.variantId} className="flex items-center justify-between gap-2 py-2 text-xs">
                      <div className="min-w-0 flex-1">
                        <p className="truncate font-bold text-[#12303A]">{line.productName}</p>
                        <p className="truncate text-[#4A636C]">
                          {line.variantName} · {formatVnd(line.unitPrice)}
                        </p>
                      </div>
                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          aria-label={`Giảm số lượng ${line.variantName}`}
                          onClick={() => updateLineQuantity(line.variantId, line.quantity - 1)}
                          className="inline-flex h-7 w-7 items-center justify-center rounded-lg border border-[#12303A]/15 text-[#12303A] hover:bg-[var(--color-surface)]"
                        >
                          <Minus className="h-3.5 w-3.5" />
                        </button>
                        <span className="w-6 text-center font-bold text-[#12303A]">
                          {line.quantity}
                        </span>
                        <button
                          type="button"
                          aria-label={`Tăng số lượng ${line.variantName}`}
                          disabled={line.quantity >= line.stockQty}
                          onClick={() => updateLineQuantity(line.variantId, line.quantity + 1)}
                          className="inline-flex h-7 w-7 items-center justify-center rounded-lg border border-[#12303A]/15 text-[#12303A] hover:bg-[var(--color-surface)] disabled:opacity-40"
                        >
                          <Plus className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          aria-label={`Xóa ${line.variantName}`}
                          onClick={() => updateLineQuantity(line.variantId, 0)}
                          className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-[#9A3412] hover:bg-[#FFF0EB]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {/* Walk-in Customer / Member Phone Autocomplete */}
              <div className="space-y-2">
                <div className="grid gap-2 sm:grid-cols-2">
                  <div className="relative">
                    <label
                      htmlFor="pos-customer-phone"
                      className="mb-1 block text-xs font-semibold text-[#12303A]"
                    >
                      SĐT khách / Tìm thành viên
                    </label>
                    <input
                      id="pos-customer-phone"
                      type="text"
                      autoComplete="off"
                      value={customerPhone}
                      onFocus={() => setMemberSearchOpen(true)}
                      onChange={(e) => {
                        const val = e.target.value
                        setCustomerPhone(val)
                        setMemberSearchOpen(true)
                        if (selectedMember && val.trim() !== (selectedMember.phone ?? '')) {
                          setSelectedMember(null)
                        }
                      }}
                      placeholder="Nhập SĐT để tìm thành viên..."
                      className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
                    />

                    {memberSearchOpen &&
                      !selectedMember &&
                      customerPhone.trim().length >= 2 &&
                      memberSuggestions.length > 0 && (
                        <div
                          role="listbox"
                          aria-label="Gợi ý khách hàng thành viên"
                          className="absolute top-full left-0 z-30 mt-1 max-h-56 w-72 overflow-y-auto rounded-2xl border border-[#12303A]/15 bg-white p-1.5 shadow-lg"
                        >
                          {memberSuggestions.map((member) => (
                            <button
                              key={member.id}
                              type="button"
                              onClick={() => {
                                setSelectedMember(member)
                                setCustomerPhone(member.phone ?? member.email)
                                setCustomerName(member.fullName)
                                setMemberSearchOpen(false)
                              }}
                              className="flex w-full items-center justify-between gap-2 rounded-xl px-3 py-2 text-left text-xs hover:bg-[var(--color-surface)]"
                            >
                              <div className="min-w-0">
                                <p className="truncate font-bold text-[#12303A]">
                                  {member.phone ?? 'Chưa có SĐT'} · {member.fullName}
                                </p>
                                <p className="truncate text-[11px] text-[#4A636C]">
                                  Đã tích lũy: {formatVnd(member.totalSpent)}
                                </p>
                              </div>
                              <span
                                className={`shrink-0 rounded-full border px-2 py-0.5 text-[10px] font-bold ${
                                  MEMBERSHIP_TIER_BADGE_CLASSES[member.membershipTier]
                                }`}
                              >
                                {member.membershipTierLabel} (-{member.discountPercent}%)
                              </span>
                            </button>
                          ))}
                        </div>
                      )}
                  </div>

                  <div>
                    <label
                      htmlFor="pos-customer-name"
                      className="mb-1 block text-xs font-semibold text-[#12303A]"
                    >
                      Tên khách hàng
                    </label>
                    <input
                      id="pos-customer-name"
                      type="text"
                      value={customerName}
                      onChange={(e) => setCustomerName(e.target.value)}
                      placeholder="Khách lẻ tại quầy"
                      className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
                    />
                  </div>
                </div>

                {selectedMember && (
                  <div className="flex items-center justify-between gap-2 rounded-2xl border border-[#0B6B6A]/25 bg-[var(--color-surface)] px-3 py-2 text-xs">
                    <div className="flex items-center gap-2 min-w-0">
                      <UserCheck className="h-4 w-4 shrink-0 text-[var(--color-primary)]" />
                      <div className="min-w-0">
                        <p className="truncate font-bold text-[#12303A]">
                          {selectedMember.fullName} ({selectedMember.phone ?? selectedMember.email})
                        </p>
                        <p className="text-[11px] text-[#4A636C] flex items-center gap-1.5">
                          <Award className="h-3 w-3 text-[#92400E]" />
                          <span>
                            Hạng <strong>{selectedMember.membershipTierLabel}</strong> (Giảm{' '}
                            {selectedMember.discountPercent}%) · Tích lũy:{' '}
                            {formatVnd(selectedMember.totalSpent)}
                          </span>
                        </p>
                      </div>
                    </div>
                    <button
                      type="button"
                      aria-label="Bỏ chọn thành viên"
                      onClick={() => {
                        setSelectedMember(null)
                        setCustomerName('')
                        setCustomerPhone('')
                      }}
                      className="rounded-lg p-1 text-[#4A636C] hover:bg-white"
                    >
                      <X className="h-3.5 w-3.5" />
                    </button>
                  </div>
                )}
              </div>

              {/* Collapsible Extra Options (Branch, Voucher, Note) */}
              <div className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC]">
                <button
                  type="button"
                  aria-expanded={extraOptionsOpen || Boolean(voucherCode.trim() || note.trim())}
                  onClick={() => setExtraOptionsOpen((prev) => !prev)}
                  className="flex w-full items-center justify-between gap-2 px-3 py-2 text-xs font-semibold text-[#12303A]"
                >
                  <span className="flex items-center gap-1.5">
                    <Tag className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                    <span>
                      Mã giảm giá, chi nhánh & ghi chú
                      {matchedVoucher ? ` · ${matchedVoucher.code}` : ''}
                    </span>
                  </span>
                  {extraOptionsOpen || Boolean(voucherCode.trim() || note.trim()) ? (
                    <ChevronUp className="h-4 w-4 text-[#4A636C]" />
                  ) : (
                    <ChevronDown className="h-4 w-4 text-[#4A636C]" />
                  )}
                </button>

                {(extraOptionsOpen || Boolean(voucherCode.trim() || note.trim())) && (
                  <div className="space-y-2.5 border-t border-[#12303A]/10 px-3 py-2.5">
                    {branches.length > 0 && (
                      <div>
                        <label
                          htmlFor="pos-branch"
                          className="mb-1 block text-xs font-semibold text-[#12303A]"
                        >
                          Chi nhánh bán hàng
                        </label>
                        <select
                          id="pos-branch"
                          value={branchId}
                          onChange={(e) => setBranchId(e.target.value ? Number(e.target.value) : '')}
                          className="h-9 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs"
                        >
                          {branches.map((branch) => (
                            <option key={branch.id} value={branch.id}>
                              {branch.name}
                            </option>
                          ))}
                        </select>
                      </div>
                    )}

                    <div>
                      <label
                        htmlFor="pos-voucher"
                        className="mb-1 block text-xs font-semibold text-[#12303A]"
                      >
                        Mã giảm giá (tùy chọn)
                      </label>
                      <div className="flex gap-2">
                        <input
                          id="pos-voucher"
                          type="text"
                          value={voucherCode}
                          onChange={(e) => setVoucherCode(e.target.value.toUpperCase())}
                          placeholder="Nhập mã giảm giá..."
                          className="h-9 flex-1 rounded-xl border border-[#12303A]/15 bg-white px-3 font-mono text-xs uppercase"
                        />
                        {availableVouchers.length > 0 && (
                          <select
                            aria-label="Chọn mã giảm giá nhanh"
                            value={matchedVoucher ? matchedVoucher.code : ''}
                            onChange={(e) => setVoucherCode(e.target.value)}
                            className="h-9 max-w-[150px] rounded-xl border border-[#12303A]/15 bg-white px-2 text-xs"
                          >
                            <option value="">Chọn mã...</option>
                            {availableVouchers.map((v) => (
                              <option key={v.id} value={v.code}>
                                {v.code} (còn {v.remainingCount})
                              </option>
                            ))}
                          </select>
                        )}
                      </div>
                    </div>

                    <div>
                      <label htmlFor="pos-note" className="mb-1 block text-xs font-semibold text-[#12303A]">
                        Ghi chú đơn hàng
                      </label>
                      <input
                        id="pos-note"
                        type="text"
                        value={note}
                        onChange={(e) => setNote(e.target.value)}
                        placeholder="Ghi chú thêm nếu có..."
                        className="h-9 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs"
                      />
                    </div>
                  </div>
                )}
              </div>
            </div>

            {/* Pinned bottom: Payment Method, Totals & Submit */}
            <div className="shrink-0 space-y-2.5 border-t border-[#12303A]/10 pt-3">
              {/* Payment Method Toggle */}
              <div className="space-y-2">
                <p className="text-xs font-bold text-[#12303A]">Hình thức thu tiền tại quầy</p>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setPaymentMethod('CASH')}
                    className={`flex items-center justify-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-bold transition-colors ${
                      paymentMethod === 'CASH'
                        ? 'border-[#047857] bg-[#ECFDF5] text-[#047857]'
                        : 'border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
                    }`}
                  >
                    <Banknote className="h-4 w-4" />
                    <span>Tiền mặt</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setPaymentMethod('PAYOS')}
                    className={`flex items-center justify-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-bold transition-colors ${
                      paymentMethod === 'PAYOS'
                        ? 'border-[var(--color-primary)] bg-[var(--color-surface)] text-[var(--color-primary)]'
                        : 'border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
                    }`}
                  >
                    <QrCode className="h-4 w-4" />
                    <span>Chuyển khoản</span>
                  </button>
                </div>

                {paymentMethod === 'CASH' && (
                  <div className="rounded-2xl bg-[#FAFCFC] p-2.5 space-y-2 border border-[#12303A]/10">
                    <div className="flex items-center justify-between gap-2">
                      <label
                        htmlFor="pos-cash-received"
                        className="text-xs font-semibold text-[#12303A]"
                      >
                        Tiền khách đưa
                      </label>
                      <input
                        id="pos-cash-received"
                        type="text"
                        inputMode="numeric"
                        value={cashReceivedInput}
                        onChange={(e) => setCashReceivedInput(e.target.value)}
                        placeholder={totalDue > 0 ? String(totalDue) : '0'}
                        className="h-8 w-36 rounded-lg border border-[#12303A]/15 bg-white px-2.5 text-right text-xs font-bold text-[#12303A]"
                      />
                    </div>
                    <div className="flex flex-wrap gap-1.5">
                      {[totalDue, 200_000, 500_000, 1_000_000]
                        .filter((amt, idx, arr) => amt > 0 && arr.indexOf(amt) === idx)
                        .map((amt) => (
                          <button
                            key={amt}
                            type="button"
                            onClick={() => setCashReceivedInput(String(amt))}
                            className="rounded-lg border border-[#12303A]/12 bg-white px-2 py-1 text-[11px] font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                          >
                            {amt === totalDue ? 'Vừa đủ' : formatVnd(amt)}
                          </button>
                        ))}
                    </div>
                    {cashReceivedAmount > 0 && (
                      <div className="flex justify-between text-xs pt-1 border-t border-[#12303A]/10">
                        <span className="text-[#4A636C]">Tiền thối lại</span>
                        <strong className={changeAmount >= 0 ? 'text-[#047857]' : 'text-[#9A3412]'}>
                          {changeAmount >= 0
                            ? formatVnd(changeAmount)
                            : `Thiếu ${formatVnd(Math.abs(changeAmount))}`}
                        </strong>
                      </div>
                    )}
                  </div>
                )}
              </div>

              {/* Totals & Submit */}
              <div className="space-y-1 border-t border-[#12303A]/10 pt-2.5 text-xs">
                <div className="flex justify-between text-[#4A636C]">
                  <span>Tạm tính</span>
                  <span className="font-semibold text-[#12303A]">{formatVnd(subtotal)}</span>
                </div>
                {memberDiscount > 0 && selectedMember && (
                  <div className="flex justify-between text-[#0B6B6A]">
                    <span>
                      Ưu đãi thành viên {selectedMember.membershipTierLabel} (-
                      {selectedMember.discountPercent}%)
                    </span>
                    <span className="font-semibold">-{formatVnd(memberDiscount)}</span>
                  </div>
                )}
                {estimatedDiscount > 0 && (
                  <div className="flex justify-between text-[#047857]">
                    <span>Mã giảm giá ({matchedVoucher?.code})</span>
                    <span className="font-semibold">-{formatVnd(estimatedDiscount)}</span>
                  </div>
                )}
                <div className="flex justify-between text-base font-bold text-[#12303A] pt-0.5">
                  <span>Tổng thanh toán</span>
                  <span className="text-[var(--color-primary)]">{formatVnd(totalDue)}</span>
                </div>
              </div>

              <button
                type="button"
                disabled={cartLines.length === 0 || checkoutMutation.isPending}
                onClick={() => checkoutMutation.mutate()}
                className="btn-press inline-flex h-11 w-full items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-sm font-bold text-white disabled:cursor-not-allowed disabled:opacity-45"
              >
                {paymentMethod === 'CASH' ? (
                  <>
                    <Banknote className="h-4 w-4" />
                    <span>
                      {checkoutMutation.isPending
                        ? 'Đang xử lý...'
                        : 'Thu tiền mặt & Hoàn tất đơn (F9)'}
                    </span>
                  </>
                ) : (
                  <>
                    <QrCode className="h-4 w-4" />
                    <span>
                      {checkoutMutation.isPending
                        ? 'Đang tạo mã...'
                        : 'Tạo đơn chuyển khoản (F9)'}
                    </span>
                  </>
                )}
              </button>
            </div>
          </div>
        </aside>
      </div>
    </div>
  )
}
