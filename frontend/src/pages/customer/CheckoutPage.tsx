import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  CreditCard,
  LocateFixed,
  MapPin,
  ShoppingBag,
  Tag,
  Truck,
  X,
} from 'lucide-react'
import { LazyLeafletMap as LeafletMap, type LeafletMapMarker } from '../../components/LazyLeafletMap'
import { browserNavigation, userApi } from '../../lib/api'
import { branchApi } from '../../lib/branchApi'
import { cartApi } from '../../lib/cartApi'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import { fetchOsrmRoute } from '../../lib/routing'
import { voucherApi } from '../../lib/voucherApi'
import { useAuthStore } from '../../stores/authStore'
import { formatVnd } from '../../types/catalog'
import {
  calculateShippingFee,
  getCommerceErrorMessage,
  NAME_TAG_LABELS,
  NAME_TAG_PRICING,
  PAYMENT_METHOD_LABELS,
  type CheckoutRequest,
  type NameTagType,
  type PaymentMethod,
} from '../../types/commerce'
import type { VoucherPreviewResponse, VoucherResponse } from '../../types/voucher'

export function CheckoutPage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const initialVoucherParam = searchParams.get('voucher')?.trim().toUpperCase() ?? ''
  const autoAppliedVoucherRef = useRef(false)
  const queryClient = useQueryClient()
  const user = useAuthStore((state) => state.user)

  const cartQuery = useQuery({
    queryKey: ['cart'],
    queryFn: cartApi.getCart,
  })

  const meQuery = useQuery({
    queryKey: ['users', 'me'],
    queryFn: userApi.getMe,
    retry: false,
  })

  const addressesQuery = useQuery({
    queryKey: ['users', 'me', 'addresses'],
    queryFn: userApi.listAddresses,
  })

  const addresses = addressesQuery.data ?? []
  const [addressMode, setAddressMode] = useState<'saved' | 'manual'>('manual')
  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null)
  const [addressInitialized, setAddressInitialized] = useState(false)

  const [receiverName, setReceiverName] = useState(user?.fullName ?? '')
  const [receiverPhone, setReceiverPhone] = useState(user?.phone ?? '')
  const [shippingAddress, setShippingAddress] = useState('')
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('COD')
  const [note, setNote] = useState('')
  const [customCoords, setCustomCoords] = useState<{ lat: number; lng: number } | null>(null)
  const [mapNote, setMapNote] = useState<string | null>(null)
  const [voucherInput, setVoucherInput] = useState('')
  const [appliedVoucher, setAppliedVoucher] = useState<VoucherPreviewResponse | null>(null)
  const [voucherError, setVoucherError] = useState<string | null>(null)
  const [shippingVoucherInput, setShippingVoucherInput] = useState('')
  const [appliedShippingVoucher, setAppliedShippingVoucher] =
    useState<VoucherPreviewResponse | null>(null)
  const [shippingVoucherError, setShippingVoucherError] = useState<string | null>(null)
  const [nameTagType, setNameTagType] = useState<NameTagType>('NONE')
  const [nameTagBossName, setNameTagBossName] = useState('')
  const [nameTagSenName, setNameTagSenName] = useState('')
  const [checkoutOsrmCoords, setCheckoutOsrmCoords] = useState<[number, number][] | null>(null)
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [redirecting, setRedirecting] = useState(false)

  const branchesQuery = useQuery({
    queryKey: ['branches', 'public'],
    queryFn: branchApi.listPublicBranches,
  })

  const availableVouchersQuery = useQuery({
    queryKey: ['vouchers', 'available'],
    queryFn: voucherApi.listAvailableVouchers,
    staleTime: 0,
    refetchOnMount: 'always',
  })

  useEffect(() => {
    if (addressInitialized || !addressesQuery.isSuccess) return
    if (addresses.length > 0) {
      const defaultAddr = addresses.find((addr) => addr.isDefault) ?? addresses[0]
      setAddressMode('saved')
      setSelectedAddressId(defaultAddr.id)
    } else {
      setAddressMode('manual')
      setSelectedAddressId(null)
    }
    setAddressInitialized(true)
  }, [addresses, addressesQuery.isSuccess, addressInitialized])

  const checkoutMutation = useMutation({
    mutationFn: async (payload: CheckoutRequest) => {
      const order = await orderApi.checkout(payload)
      queryClient.invalidateQueries({ queryKey: ['cart'] })
      queryClient.invalidateQueries({ queryKey: ['orders'] })
      queryClient.invalidateQueries({ queryKey: ['vouchers'] })
      queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })

      if (payload.paymentMethod === 'PAYOS') {
        setRedirecting(true)
        try {
          const payos = await paymentApi.createPayosPayment(order.code)
          browserNavigation.assign(payos.checkoutUrl)
        } catch (err) {
          setRedirecting(false)
          navigate(`/orders/${order.code}`, { replace: true })
          throw err
        }
        return
      }

      navigate(`/orders/${order.code}`, { replace: true })
    },
    onError: (err) => {
      setSubmitError(
        getCommerceErrorMessage(err, 'Không thể hoàn tất đặt hàng. Vui lòng thử lại.'),
      )
    },
  })

  const cart = cartQuery.data ?? { items: [], totalQuantity: 0, subtotal: 0 }

  const selectedSavedAddress = useMemo(
    () => addresses.find((a) => a.id === selectedAddressId) ?? null,
    [addresses, selectedAddressId],
  )

  const activeCoords = useMemo(() => {
    if (customCoords) {
      return customCoords
    }
    if (
      addressMode === 'saved' &&
      selectedSavedAddress?.latitude != null &&
      selectedSavedAddress?.longitude != null
    ) {
      return {
        lat: selectedSavedAddress.latitude,
        lng: selectedSavedAddress.longitude,
      }
    }
    return null
  }, [addressMode, customCoords, selectedSavedAddress])

  const quoteQuery = useQuery({
    queryKey: [
      'orders',
      'shipping-quote',
      addressMode,
      addressMode === 'saved' ? selectedAddressId : null,
      customCoords?.lat ?? null,
      customCoords?.lng ?? null,
      cart.subtotal,
    ],
    queryFn: () =>
      orderApi.quoteShipping({
        addressId: addressMode === 'saved' ? selectedAddressId : null,
        shippingLatitude: customCoords?.lat ?? null,
        shippingLongitude: customCoords?.lng ?? null,
        subtotal: cart.subtotal,
      }),
    enabled: cart.items.length > 0,
  })

  const previewVoucherMutation = useMutation({
    mutationFn: ({
      code,
      subtotal,
      shippingFee: quoteShippingFee,
    }: {
      code: string
      subtotal: number
      shippingFee?: number
      targetSlot?: 'ORDER' | 'SHIPPING'
    }) =>
      voucherApi.previewVoucher(
        quoteShippingFee !== undefined
          ? { code, subtotal, shippingFee: quoteShippingFee }
          : { code, subtotal },
      ),
    onSuccess: (res, variables) => {
      const matchedCatalog = availableVouchersQuery.data?.find((v) => v.code === res.code)
      const scope =
        res.voucherScope ??
        matchedCatalog?.voucherScope ??
        variables.targetSlot ??
        'ORDER'

      if (scope === 'SHIPPING') {
        if (variables.targetSlot === 'ORDER') {
          setVoucherError('Mã này là ưu đãi phí vận chuyển, đã tự động chuyển sang mục vận chuyển.')
        } else {
          setVoucherError(null)
        }
        if (variables.shippingFee === undefined && shippingFee > 0) {
          previewVoucherMutation.mutate({
            code: res.code,
            subtotal: variables.subtotal,
            shippingFee,
            targetSlot: 'SHIPPING',
          })
          return
        }
        setAppliedShippingVoucher(res)
        setShippingVoucherInput(res.code)
        setShippingVoucherError(null)
      } else {
        if (variables.targetSlot === 'SHIPPING') {
          setShippingVoucherError('Mã này chỉ giảm giá trị đơn hàng, vui lòng áp dụng ở ô Mã giảm giá đơn hàng.')
          return
        }
        setAppliedVoucher(res)
        setVoucherInput(res.code)
        setVoucherError(null)
      }
    },
    onError: (err, variables) => {
      const msg = getCommerceErrorMessage(err, 'Không thể áp dụng phiếu giảm giá.')
      if (variables.targetSlot === 'SHIPPING') {
        setAppliedShippingVoucher(null)
        setShippingVoucherError(msg)
      } else {
        setAppliedVoucher(null)
        setVoucherError(msg)
      }
    },
  })

  useEffect(() => {
    const branchLat = quoteQuery.data?.branchLat
    const branchLng = quoteQuery.data?.branchLng
    if (!activeCoords || branchLat == null || branchLng == null) {
      setCheckoutOsrmCoords(null)
      return
    }
    const controller = new AbortController()
    let active = true
    void fetchOsrmRoute(branchLat, branchLng, activeCoords.lat, activeCoords.lng, controller.signal)
      .then((route) => {
        if (active) {
          setCheckoutOsrmCoords(route.coordinates.length >= 2 ? route.coordinates : null)
        }
      })
    return () => {
      active = false
      controller.abort()
    }
  }, [activeCoords, quoteQuery.data?.branchLat, quoteQuery.data?.branchLng])

  useEffect(() => {
    if (
      !autoAppliedVoucherRef.current &&
      initialVoucherParam &&
      cart.items.length > 0 &&
      cart.subtotal > 0
    ) {
      autoAppliedVoucherRef.current = true
      setVoucherInput(initialVoucherParam)
      previewVoucherMutation.mutate({ code: initialVoucherParam, subtotal: cart.subtotal })
    }
  }, [cart.items.length, cart.subtotal, initialVoucherParam])

  if (cartQuery.isLoading || addressesQuery.isLoading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang chuẩn bị thông tin thanh toán...
        </div>
      </div>
    )
  }

  if (cartQuery.isError) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{getCommerceErrorMessage(cartQuery.error, 'Không thể tải giỏ hàng.')}</span>
        </div>
      </div>
    )
  }

  if (cart.items.length === 0 && !redirecting && !checkoutMutation.isPending) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center shadow-xs">
          <ShoppingBag className="mx-auto h-12 w-12 text-[var(--color-primary)] opacity-70" />
          <h1 className="mt-4 text-2xl font-bold text-[#12303A]">Giỏ hàng đang trống</h1>
          <p className="mt-2 text-sm text-[#4A636C]">
            Vui lòng thêm sản phẩm vào giỏ hàng trước khi tiến hành thanh toán.
          </p>
          <Link
            to="/products"
            className="btn-press mt-6 inline-flex h-11 items-center rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white"
          >
            Quay lại cửa hàng
          </Link>
        </div>
      </div>
    )
  }

  const shippingQuote = quoteQuery.data
  const shippingFee = shippingQuote?.shippingFee ?? calculateShippingFee(cart.subtotal)
  const memberDiscountPercent = meQuery.data?.memberDiscountPercent ?? user?.memberDiscountPercent ?? 0
  const memberTierLabel = meQuery.data?.membershipTierLabel ?? user?.membershipTierLabel ?? 'Đồng'
  const memberDiscount =
    memberDiscountPercent > 0 ? Math.floor((cart.subtotal * memberDiscountPercent) / 100) : 0
  const discount = appliedVoucher?.discountAmount ?? 0
  const shippingDiscount = Math.min(shippingFee, appliedShippingVoucher?.discountAmount ?? 0)
  const effectiveShippingFee = Math.max(0, shippingFee - shippingDiscount)
  const nameTagFee = NAME_TAG_PRICING[nameTagType]
  const total =
    Math.max(0, cart.subtotal - memberDiscount - discount) + effectiveShippingFee + nameTagFee

  const activeBranches = branchesQuery.data ?? []
  const mapMarkers: LeafletMapMarker[] = [
    ...activeBranches.map((b) => ({
      id: `branch-${b.id}`,
      lat: b.latitude,
      lng: b.longitude,
      label: b.isHeadquarters ? `${b.name} (Cơ sở chính)` : b.name,
      kind: 'branch' as const,
    })),
    ...(activeCoords
      ? [
          {
            id: 'checkout-customer-pin',
            lat: activeCoords.lat,
            lng: activeCoords.lng,
            label: 'Điểm nhận hàng của bạn',
            kind: 'customer' as const,
          },
        ]
      : []),
  ]

  const mapPolylines: Array<[number, number][]> =
    checkoutOsrmCoords && checkoutOsrmCoords.length >= 2
      ? [checkoutOsrmCoords]
      : activeCoords &&
          shippingQuote?.branchLat != null &&
          shippingQuote?.branchLng != null
        ? [
            [
              [shippingQuote.branchLat, shippingQuote.branchLng],
              [activeCoords.lat, activeCoords.lng],
            ],
          ]
        : []

  const mapCenter: [number, number] | undefined = activeCoords
    ? [activeCoords.lat, activeCoords.lng]
    : activeBranches.length > 0
      ? [activeBranches[0].latitude, activeBranches[0].longitude]
      : undefined
  const mapZoom = activeCoords || activeBranches.length > 0 ? 13 : undefined

  const handleUseCurrentGps = () => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setMapNote('Trình duyệt không hỗ trợ định vị GPS.')
      return
    }
    setMapNote(null)
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setCustomCoords({
          lat: Number(pos.coords.latitude.toFixed(6)),
          lng: Number(pos.coords.longitude.toFixed(6)),
        })
      },
      () => {
        setMapNote('Không thể lấy vị trí hiện tại. Vui lòng chọn trực tiếp trên bản đồ.')
      },
      { enableHighAccuracy: true, timeout: 10000 },
    )
  }

  const handleApplyOrderVoucherCode = (rawCode: string) => {
    const normalized = rawCode.trim().toUpperCase()
    if (!normalized) {
      setVoucherError('Vui lòng nhập mã giảm giá.')
      return
    }
    setVoucherError(null)
    const matched = availableVouchers.find((v) => v.code === normalized)
    if (matched?.voucherScope === 'SHIPPING') {
      previewVoucherMutation.mutate({
        code: normalized,
        subtotal: cart.subtotal,
        shippingFee,
        targetSlot: 'SHIPPING',
      })
      return
    }
    previewVoucherMutation.mutate({ code: normalized, subtotal: cart.subtotal })
  }

  const handleApplyShippingVoucherCode = (rawCode: string) => {
    const normalized = rawCode.trim().toUpperCase()
    if (!normalized) {
      setShippingVoucherError('Vui lòng nhập mã giảm phí vận chuyển.')
      return
    }
    setShippingVoucherError(null)
    previewVoucherMutation.mutate({
      code: normalized,
      subtotal: cart.subtotal,
      shippingFee,
      targetSlot: 'SHIPPING',
    })
  }

  const availableVouchers: VoucherResponse[] = availableVouchersQuery.data ?? []
  const orderVouchers = availableVouchers.filter((v) => (v.voucherScope ?? 'ORDER') === 'ORDER')
  const shippingVouchers = availableVouchers.filter((v) => v.voucherScope === 'SHIPPING')

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    setSubmitError(null)

    const trimmedNote = note.trim() || undefined
    const coordExtras: Pick<CheckoutRequest, 'shippingLatitude' | 'shippingLongitude'> =
      customCoords
        ? {
            shippingLatitude: customCoords.lat,
            shippingLongitude: customCoords.lng,
          }
        : {}
    const voucherExtras: Pick<CheckoutRequest, 'voucherCode' | 'shippingVoucherCode'> = {
      ...(appliedVoucher ? { voucherCode: appliedVoucher.code } : {}),
      ...(appliedShippingVoucher ? { shippingVoucherCode: appliedShippingVoucher.code } : {}),
    }

    if ((nameTagType === 'BOSS' || nameTagType === 'BOTH') && !nameTagBossName.trim()) {
      setSubmitError('Vui lòng nhập tên Boss muốn làm thẻ tên.')
      return
    }
    if ((nameTagType === 'SEN' || nameTagType === 'BOTH') && !nameTagSenName.trim()) {
      setSubmitError('Vui lòng nhập tên Sen muốn làm thẻ tên.')
      return
    }

    const nameTagExtras: Pick<
      CheckoutRequest,
      'nameTagType' | 'nameTagBossName' | 'nameTagSenName'
    > =
      nameTagType !== 'NONE'
        ? {
            nameTagType,
            ...(nameTagType === 'BOSS' || nameTagType === 'BOTH'
              ? { nameTagBossName: nameTagBossName.trim() }
              : {}),
            ...(nameTagType === 'SEN' || nameTagType === 'BOTH'
              ? { nameTagSenName: nameTagSenName.trim() }
              : {}),
          }
        : {}

    if (addressMode === 'saved' && selectedAddressId !== null) {
      checkoutMutation.mutate({
        addressId: selectedAddressId,
        paymentMethod,
        note: trimmedNote,
        ...coordExtras,
        ...voucherExtras,
        ...nameTagExtras,
      })
      return
    }

    if (!receiverName.trim() || !receiverPhone.trim() || !shippingAddress.trim()) {
      setSubmitError('Vui lòng nhập đầy đủ tên người nhận, số điện thoại và địa chỉ giao hàng.')
      return
    }

    checkoutMutation.mutate({
      receiverName: receiverName.trim(),
      receiverPhone: receiverPhone.trim(),
      shippingAddress: shippingAddress.trim(),
      paymentMethod,
      note: trimmedNote,
      ...coordExtras,
      ...voucherExtras,
      ...nameTagExtras,
    })
  }

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <Link
        to="/cart"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#4A636C] hover:text-[var(--color-primary)]"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại giỏ hàng
      </Link>

      <div>
        <h1 className="text-2xl font-bold text-[#12303A] sm:text-3xl">Thanh toán đơn hàng</h1>
        <p className="mt-1 text-sm text-[#4A636C]">
          Chọn địa chỉ nhận hàng và phương thức thanh toán phù hợp.
        </p>
      </div>

      {submitError && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{submitError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="grid gap-8 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-7">
          {/* Shipping Address */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center justify-between gap-2 border-b border-[#12303A]/10 pb-3">
              <div className="flex items-center gap-2">
                <MapPin className="h-5 w-5 text-[var(--color-primary)]" />
                <h2 className="text-lg font-bold text-[#12303A]">Thông tin giao hàng</h2>
              </div>
              <Link
                to="/profile"
                className="text-xs font-semibold text-[var(--color-primary)] hover:underline"
              >
                Quản lý sổ địa chỉ
              </Link>
            </div>

            {addresses.length > 0 && (
              <div className="space-y-2.5">
                {addresses.map((addr) => {
                  const checked = addressMode === 'saved' && selectedAddressId === addr.id
                  return (
                    <label
                      key={addr.id}
                      className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-3.5 transition-colors ${
                        checked
                          ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)]'
                          : 'border-[#12303A]/12 bg-white hover:bg-[#FAFCFC]'
                      }`}
                    >
                      <input
                        type="radio"
                        name="shipping-source"
                        checked={checked}
                        onChange={() => {
                          setAddressMode('saved')
                          setSelectedAddressId(addr.id)
                          setCustomCoords(null)
                        }}
                        className="mt-1 h-4 w-4 accent-[var(--color-primary)]"
                      />
                      <div className="flex-1 text-sm">
                        <div className="flex flex-wrap items-center gap-2 font-bold text-[#12303A]">
                          <span>{addr.receiverName}</span>
                          <span>· {addr.phone}</span>
                          {addr.isDefault && (
                            <span className="rounded-full bg-[var(--color-badge)] px-2 py-0.5 text-[10px] font-bold text-[#12303A]">
                              Mặc định
                            </span>
                          )}
                        </div>
                        <p className="mt-1 text-xs text-[#4A636C]">
                          {addr.street}, {addr.ward}, {addr.district}, {addr.province}
                        </p>
                      </div>
                    </label>
                  )
                })}

                <label
                  className={`flex cursor-pointer items-center gap-3 rounded-2xl border p-3.5 text-sm font-semibold transition-colors ${
                    addressMode === 'manual'
                      ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)] text-[#12303A]'
                      : 'border-[#12303A]/12 bg-white text-[#4A636C]'
                  }`}
                >
                  <input
                    type="radio"
                    name="shipping-source"
                    checked={addressMode === 'manual'}
                    onChange={() => {
                      setAddressMode('manual')
                      setCustomCoords(null)
                    }}
                    className="h-4 w-4 accent-[var(--color-primary)]"
                  />
                  <span>Nhập địa chỉ giao hàng khác</span>
                </label>
              </div>
            )}

            {addressMode === 'manual' && (
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label
                    htmlFor="checkout-receiver-name"
                    className="mb-1.5 block text-xs font-bold text-[#12303A]"
                  >
                    Tên người nhận
                  </label>
                  <input
                    id="checkout-receiver-name"
                    type="text"
                    required
                    maxLength={150}
                    value={receiverName}
                    onChange={(e) => setReceiverName(e.target.value)}
                    placeholder="Nguyễn Văn An"
                    className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                  />
                </div>
                <div>
                  <label
                    htmlFor="checkout-receiver-phone"
                    className="mb-1.5 block text-xs font-bold text-[#12303A]"
                  >
                    Số điện thoại nhận hàng
                  </label>
                  <input
                    id="checkout-receiver-phone"
                    type="tel"
                    required
                    maxLength={30}
                    value={receiverPhone}
                    onChange={(e) => setReceiverPhone(e.target.value)}
                    placeholder="0901234567"
                    className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                  />
                </div>
                <div className="sm:col-span-2">
                  <label
                    htmlFor="checkout-shipping-address"
                    className="mb-1.5 block text-xs font-bold text-[#12303A]"
                  >
                    Địa chỉ giao hàng
                  </label>
                  <input
                    id="checkout-shipping-address"
                    type="text"
                    required
                    maxLength={500}
                    value={shippingAddress}
                    onChange={(e) => setShippingAddress(e.target.value)}
                    placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành"
                    className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                  />
                </div>
              </div>
            )}

            <div className="space-y-3 rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <p className="text-xs font-bold text-[#12303A]">
                    Bản đồ chọn điểm giao &amp; tính phí theo khoảng cách
                  </p>
                  <p className="text-[11px] text-[#4A636C]">
                    15.000đ cho 3km đầu + 5.000đ/km tiếp theo (0đ ship trong ≤ 15km với đơn ≥ 500.000đ)
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={handleUseCurrentGps}
                    className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-[var(--color-primary)]/30 bg-white px-2.5 text-xs font-semibold text-[var(--color-primary)] hover:bg-[var(--color-surface)]"
                  >
                    <LocateFixed className="h-3.5 w-3.5" />
                    <span>Vị trí hiện tại (GPS)</span>
                  </button>
                  {customCoords && (
                    <button
                      type="button"
                      onClick={() => setCustomCoords(null)}
                      className="inline-flex h-8 items-center rounded-lg border border-[#12303A]/15 bg-white px-2.5 text-xs font-semibold text-[#4A636C]"
                    >
                      Xóa ghim
                    </button>
                  )}
                </div>
              </div>

              {mapNote && (
                <p className="text-xs font-medium text-[#9A3412]">{mapNote}</p>
              )}

              <LeafletMap
                testId="checkout-delivery-map"
                interactivePick
                showAddressSearch
                heightClassName="h-60"
                center={mapCenter}
                zoom={mapZoom}
                markers={mapMarkers}
                polylines={mapPolylines}
                onPickLocation={(lat, lng, resolvedAddress) => {
                  setCustomCoords({
                    lat: Number(lat.toFixed(6)),
                    lng: Number(lng.toFixed(6)),
                  })
                  setMapNote(null)
                  if (addressMode === 'manual' && resolvedAddress && !shippingAddress.trim()) {
                    setShippingAddress(resolvedAddress)
                  }
                }}
              />

              {shippingQuote?.branchName && (
                <div className="rounded-xl border border-[#0B6B6A]/20 bg-[var(--color-surface)] px-3.5 py-2.5 text-xs text-[#12303A]">
                  <p className="font-semibold">
                    Xuất phát từ: <span className="text-[#0B6B6A]">{shippingQuote.branchName}</span>
                    {shippingQuote.distanceKm !== null && (
                      <span> · Khoảng cách: {shippingQuote.distanceKm.toFixed(1)} km</span>
                    )}
                  </p>
                  {shippingQuote.branchAddress && (
                    <p className="mt-0.5 text-[11px] text-[#4A636C]">
                      {shippingQuote.branchAddress}
                    </p>
                  )}
                </div>
              )}
            </div>

            <div>
              <label
                htmlFor="checkout-note"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Ghi chú đơn hàng (tùy chọn)
              </label>
              <textarea
                id="checkout-note"
                rows={2}
                maxLength={1000}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="VD: Giao giờ hành chính, gọi trước khi tới..."
                className="w-full rounded-xl border border-[#12303A]/18 p-3 text-sm"
              />
            </div>
          </section>

          {/* Vouchers (Dual Stacking: Order + Shipping) */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#12303A]/10 pb-3">
              <div>
                <div className="flex items-center gap-2">
                  <Tag className="h-5 w-5 text-[var(--color-primary)]" />
                  <h2 className="text-lg font-bold text-[#12303A]">Phiếu giảm giá</h2>
                </div>
                <p className="mt-0.5 text-xs text-[#4A636C]">
                  Có thể dùng đồng thời 1 mã giảm giá đơn hàng và 1 mã ưu đãi phí vận chuyển.
                </p>
              </div>
              {availableVouchers.length > 0 && (
                <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-xs font-bold text-[var(--color-primary)]">
                  {availableVouchers.length} mã khả dụng
                </span>
              )}
            </div>

            {availableVouchersQuery.isLoading ? (
              <p className="text-xs text-[#4A636C]">Đang tải phiếu giảm giá khả dụng...</p>
            ) : availableVouchers.length > 0 ? (
              <div className="space-y-4">
                {orderVouchers.length > 0 && (
                  <div className="space-y-2">
                    <p className="text-xs font-semibold text-[#4A636C]">
                      Mã giảm giá đơn hàng (nhấn để áp dụng ngay):
                    </p>
                    <div className="grid gap-2 sm:grid-cols-2">
                      {orderVouchers.map((v) => {
                        const isSelected = appliedVoucher?.code === v.code
                        const minAmount = v.minOrderAmount ?? 0
                        const missingAmount = Math.max(0, minAmount - cart.subtotal)
                        const discountSummary =
                          v.discountType === 'PERCENT'
                            ? `Giảm ${v.discountValue}%${
                                v.maxDiscountAmount
                                  ? ` (tối đa ${formatVnd(v.maxDiscountAmount)})`
                                  : ''
                              }`
                            : `Giảm ${formatVnd(v.discountValue)}`
                        return (
                          <button
                            key={v.id}
                            type="button"
                            onClick={() => handleApplyOrderVoucherCode(v.code)}
                            className={`rounded-2xl border p-3 text-left transition-colors ${
                              isSelected
                                ? 'border-[var(--color-primary)] bg-[var(--color-surface)]'
                                : 'border-[#12303A]/12 bg-[#FAFCFC] hover:border-[var(--color-primary)]/45'
                            }`}
                          >
                            <div className="flex items-center justify-between gap-2">
                              <span className="font-mono text-xs font-bold text-[var(--color-primary)]">
                                {v.code}
                              </span>
                              <span className="rounded-full bg-[#FFF7E0] px-2 py-0.5 text-[10px] font-bold text-[#78350F]">
                                Số lượng: {v.remainingCount}
                              </span>
                            </div>
                            <p className="mt-1 text-xs font-bold text-[#12303A]">{v.name}</p>
                            <p className="mt-0.5 text-[11px] font-semibold text-[#0B6B6A]">
                              {discountSummary}
                            </p>
                            {minAmount > 0 && (
                              <p
                                className={`mt-0.5 text-[10px] ${
                                  missingAmount > 0
                                    ? 'font-semibold text-[#78350F]'
                                    : 'text-[#4A636C]'
                                }`}
                              >
                                {missingAmount > 0
                                  ? `Đơn từ ${formatVnd(minAmount)} (còn thiếu ${formatVnd(missingAmount)})`
                                  : `Đơn tối thiểu ${formatVnd(minAmount)}`}
                              </p>
                            )}
                          </button>
                        )
                      })}
                    </div>
                  </div>
                )}

                {shippingVouchers.length > 0 && (
                  <div className="space-y-2">
                    <p className="text-xs font-semibold text-[#4A636C]">
                      Mã ưu đãi phí vận chuyển (nhấn để dùng kèm):
                    </p>
                    <div className="grid gap-2 sm:grid-cols-2">
                      {shippingVouchers.map((v) => {
                        const isSelected = appliedShippingVoucher?.code === v.code
                        const minAmount = v.minOrderAmount ?? 0
                        const missingAmount = Math.max(0, minAmount - cart.subtotal)
                        const discountSummary =
                          v.discountType === 'FREE_SHIP'
                            ? `Miễn phí vận chuyển${
                                v.maxDiscountAmount
                                  ? ` (tối đa ${formatVnd(v.maxDiscountAmount)})`
                                  : ''
                              }`
                            : v.discountType === 'PERCENT'
                              ? `Giảm ${v.discountValue}% phí vận chuyển${
                                  v.maxDiscountAmount
                                    ? ` (tối đa ${formatVnd(v.maxDiscountAmount)})`
                                    : ''
                                }`
                              : `Giảm ${formatVnd(v.discountValue)} phí vận chuyển`
                        return (
                          <button
                            key={v.id}
                            type="button"
                            onClick={() => handleApplyShippingVoucherCode(v.code)}
                            className={`rounded-2xl border p-3 text-left transition-colors ${
                              isSelected
                                ? 'border-[#0B6B6A] bg-[#E6F4F3]'
                                : 'border-[#12303A]/12 bg-[#FAFCFC] hover:border-[#0B6B6A]/45'
                            }`}
                          >
                            <div className="flex items-center justify-between gap-2">
                              <span className="font-mono text-xs font-bold text-[#0B6B6A]">
                                {v.code}
                              </span>
                              <span className="rounded-full bg-[#E6F4F3] px-2 py-0.5 text-[10px] font-bold text-[#0B6B6A]">
                                Số lượng: {v.remainingCount}
                              </span>
                            </div>
                            <p className="mt-1 text-xs font-bold text-[#12303A]">{v.name}</p>
                            <p className="mt-0.5 text-[11px] font-semibold text-[#0B6B6A]">
                              {discountSummary}
                            </p>
                            {minAmount > 0 && (
                              <p
                                className={`mt-0.5 text-[10px] ${
                                  missingAmount > 0
                                    ? 'font-semibold text-[#78350F]'
                                    : 'text-[#4A636C]'
                                }`}
                              >
                                {missingAmount > 0
                                  ? `Đơn từ ${formatVnd(minAmount)} (còn thiếu ${formatVnd(missingAmount)})`
                                  : `Đơn tối thiểu ${formatVnd(minAmount)}`}
                              </p>
                            )}
                          </button>
                        )
                      })}
                    </div>
                  </div>
                )}
              </div>
            ) : (
              <p className="text-xs text-[#4A636C]">
                Hiện chưa có phiếu giảm giá công khai nào đang mở.
              </p>
            )}

            <div className="space-y-3 border-t border-[#12303A]/10 pt-3">
              <div className="space-y-2">
                <label
                  htmlFor="checkout-voucher-code"
                  className="block text-xs font-bold text-[#12303A]"
                >
                  Mã giảm giá đơn hàng
                </label>
                <div className="flex flex-wrap gap-2">
                  <input
                    id="checkout-voucher-code"
                    type="text"
                    value={voucherInput}
                    onChange={(e) => {
                      setVoucherInput(e.target.value.toUpperCase())
                      if (voucherError) setVoucherError(null)
                    }}
                    placeholder="Nhập mã giảm giá (VD: MOCHI20)"
                    aria-label="Mã giảm giá"
                    className="h-10 min-w-[200px] flex-1 rounded-xl border border-[#12303A]/18 px-3 text-sm uppercase"
                  />
                  <button
                    type="button"
                    disabled={previewVoucherMutation.isPending}
                    onClick={() => handleApplyOrderVoucherCode(voucherInput)}
                    className="inline-flex h-10 items-center justify-center rounded-xl bg-[#12303A] px-4 text-xs font-semibold text-white hover:bg-[#0B6B6A] disabled:opacity-60"
                  >
                    {previewVoucherMutation.isPending ? 'Đang kiểm tra...' : 'Áp dụng'}
                  </button>
                </div>

                {voucherError && (
                  <p role="alert" className="text-xs font-medium text-[#9A3412]">
                    {voucherError}
                  </p>
                )}

                {appliedVoucher && (
                  <div className="flex items-center justify-between gap-3 rounded-2xl border border-[#047857]/25 bg-[#ECFDF5] px-4 py-2.5 text-xs">
                    <div className="flex items-center gap-2 text-[#047857]">
                      <CheckCircle2 className="h-4 w-4 shrink-0" />
                      <div>
                        <span className="font-bold">{appliedVoucher.code}</span> ·{' '}
                        {appliedVoucher.name}{' '}
                        <span className="font-bold">
                          (-{formatVnd(appliedVoucher.discountAmount)})
                        </span>
                      </div>
                    </div>
                    <button
                      type="button"
                      aria-label="Bỏ phiếu giảm giá"
                      onClick={() => {
                        setAppliedVoucher(null)
                        setVoucherError(null)
                      }}
                      className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-[#047857] hover:bg-white"
                    >
                      <X className="h-4 w-4" />
                    </button>
                  </div>
                )}
              </div>

              <div className="space-y-2">
                <label
                  htmlFor="checkout-shipping-voucher-code"
                  className="block text-xs font-bold text-[#12303A]"
                >
                  Mã ưu đãi phí vận chuyển (tùy chọn)
                </label>
                <div className="flex flex-wrap gap-2">
                  <input
                    id="checkout-shipping-voucher-code"
                    type="text"
                    value={shippingVoucherInput}
                    onChange={(e) => {
                      setShippingVoucherInput(e.target.value.toUpperCase())
                      if (shippingVoucherError) setShippingVoucherError(null)
                    }}
                    placeholder="Nhập mã vận chuyển (VD: FREESHIP)"
                    aria-label="Mã giảm phí vận chuyển"
                    className="h-10 min-w-[200px] flex-1 rounded-xl border border-[#12303A]/18 px-3 text-sm uppercase"
                  />
                  <button
                    type="button"
                    disabled={previewVoucherMutation.isPending}
                    onClick={() => handleApplyShippingVoucherCode(shippingVoucherInput)}
                    className="inline-flex h-10 items-center justify-center rounded-xl border border-[#0B6B6A] bg-white px-4 text-xs font-semibold text-[#0B6B6A] hover:bg-[#E6F4F3] disabled:opacity-60"
                  >
                    Áp dụng ship
                  </button>
                </div>

                {shippingVoucherError && (
                  <p role="alert" className="text-xs font-medium text-[#9A3412]">
                    {shippingVoucherError}
                  </p>
                )}

                {appliedShippingVoucher && (
                  <div className="flex items-center justify-between gap-3 rounded-2xl border border-[#0B6B6A]/25 bg-[#E6F4F3] px-4 py-2.5 text-xs">
                    <div className="flex items-center gap-2 text-[#0B6B6A]">
                      <CheckCircle2 className="h-4 w-4 shrink-0" />
                      <div>
                        <span className="font-bold">{appliedShippingVoucher.code}</span> ·{' '}
                        {appliedShippingVoucher.name}{' '}
                        <span className="font-bold">
                          (-{formatVnd(shippingDiscount)} phí ship)
                        </span>
                      </div>
                    </div>
                    <button
                      type="button"
                      aria-label="Bỏ mã giảm phí vận chuyển"
                      onClick={() => {
                        setAppliedShippingVoucher(null)
                        setShippingVoucherError(null)
                      }}
                      className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-[#0B6B6A] hover:bg-white"
                    >
                      <X className="h-4 w-4" />
                    </button>
                  </div>
                )}
              </div>
            </div>
          </section>

          {/* Name Tag Service for Boss / Sen */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center justify-between gap-2 border-b border-[#12303A]/10 pb-3">
              <div className="flex items-center gap-2">
                <Tag className="h-5 w-5 text-[var(--color-primary)]" />
                <h2 className="text-lg font-bold text-[#12303A]">
                  Dịch vụ làm thẻ tên khắc laser (Boss / Sen)
                </h2>
              </div>
              <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[11px] font-bold text-[var(--color-primary)]">
                Tùy chọn thêm
              </span>
            </div>

            <p className="text-xs text-[#4A636C]">
              Khắc tên riêng bằng laser lên thẻ inox 304 chống gỉ cho Boss hoặc thẻ móc khóa đôi cho Sen.
            </p>

            <div className="grid gap-2.5 sm:grid-cols-2">
              {(['NONE', 'BOSS', 'SEN', 'BOTH'] as NameTagType[]).map((option) => {
                const selected = nameTagType === option
                const fee = NAME_TAG_PRICING[option]
                return (
                  <label
                    key={option}
                    className={`flex cursor-pointer items-center justify-between gap-3 rounded-2xl border p-3.5 text-xs transition-colors ${
                      selected
                        ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)]'
                        : 'border-[#12303A]/12 bg-white hover:bg-[#FAFCFC]'
                    }`}
                  >
                    <span className="flex items-center gap-2.5">
                      <input
                        type="radio"
                        name="name-tag-type"
                        value={option}
                        checked={selected}
                        onChange={() => setNameTagType(option)}
                        className="h-4 w-4 accent-[var(--color-primary)]"
                      />
                      <span className="font-bold text-[#12303A]">{NAME_TAG_LABELS[option]}</span>
                    </span>
                    <span className="font-bold text-[var(--color-primary)]">
                      {fee === 0 ? '0đ' : `+${formatVnd(fee)}`}
                    </span>
                  </label>
                )
              })}
            </div>

            {nameTagType !== 'NONE' && (
              <div className="grid gap-4 rounded-2xl border border-[var(--color-primary)]/20 bg-[var(--color-surface)]/50 p-4 sm:grid-cols-2">
                {(nameTagType === 'BOSS' || nameTagType === 'BOTH') && (
                  <div className={nameTagType === 'BOSS' ? 'sm:col-span-2' : ''}>
                    <label
                      htmlFor="checkout-nametag-boss"
                      className="mb-1.5 block text-xs font-bold text-[#12303A]"
                    >
                      Tên Boss muốn làm thẻ
                    </label>
                    <input
                      id="checkout-nametag-boss"
                      type="text"
                      maxLength={60}
                      value={nameTagBossName}
                      onChange={(e) => setNameTagBossName(e.target.value)}
                      placeholder="VD: Mochi, Bơ, Lu..."
                      className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                    />
                  </div>
                )}
                {(nameTagType === 'SEN' || nameTagType === 'BOTH') && (
                  <div className={nameTagType === 'SEN' ? 'sm:col-span-2' : ''}>
                    <label
                      htmlFor="checkout-nametag-sen"
                      className="mb-1.5 block text-xs font-bold text-[#12303A]"
                    >
                      Tên Sen muốn làm thẻ
                    </label>
                    <input
                      id="checkout-nametag-sen"
                      type="text"
                      maxLength={60}
                      value={nameTagSenName}
                      onChange={(e) => setNameTagSenName(e.target.value)}
                      placeholder="VD: Sen Minh, Gia đình Mochi..."
                      className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                    />
                  </div>
                )}
              </div>
            )}
          </section>

          {/* Payment Method */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center gap-2 border-b border-[#12303A]/10 pb-3">
              <CreditCard className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">Phương thức thanh toán</h2>
            </div>

            <div className="space-y-3">
              {(['COD', 'PAYOS'] as PaymentMethod[]).map((method) => {
                const selected = paymentMethod === method
                return (
                  <label
                    key={method}
                    className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-4 transition-colors ${
                      selected
                        ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)]'
                        : 'border-[#12303A]/12 bg-white hover:bg-[#FAFCFC]'
                    }`}
                  >
                    <input
                      type="radio"
                      name="payment-method"
                      value={method}
                      checked={selected}
                      onChange={() => setPaymentMethod(method)}
                      className="mt-1 h-4 w-4 accent-[var(--color-primary)]"
                    />
                    <div>
                      <p className="text-sm font-bold text-[#12303A]">
                        {PAYMENT_METHOD_LABELS[method]}
                      </p>
                      <p className="mt-0.5 text-xs text-[#4A636C]">
                        {method === 'COD'
                          ? 'Đơn hàng được xác nhận ngay, thanh toán tiền mặt khi nhận hàng.'
                          : 'Chuyển hướng sang cổng thanh toán PayOS (VietQR) để quét mã thanh toán trực tuyến.'}
                      </p>
                    </div>
                  </label>
                )
              })}
            </div>
          </section>
        </div>

        {/* Summary */}
        <aside className="lg:col-span-5">
          <div className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-5">
            <h2 className="text-lg font-bold text-[#12303A]">
              Đơn hàng của bạn ({cart.totalQuantity} sản phẩm)
            </h2>

            <div className="max-h-72 space-y-3 overflow-y-auto pr-1">
              {cart.items.map((item) => (
                <div
                  key={item.id}
                  className="flex items-start justify-between gap-3 rounded-2xl bg-[#FAFCFC] p-3 text-xs"
                >
                  <div>
                    <p className="font-bold text-[#12303A]">{item.productName}</p>
                    <p className="mt-0.5 text-[#4A636C]">
                      {item.variantName} × {item.quantity}
                    </p>
                  </div>
                  <span className="font-bold text-[#12303A]">{formatVnd(item.lineTotal)}</span>
                </div>
              ))}
            </div>

            <div aria-live="polite" className="space-y-2.5 border-t border-[#12303A]/10 pt-4 text-sm">
              <div className="flex justify-between text-[#4A636C]">
                <span>Tạm tính</span>
                <span className="font-semibold text-[#12303A]">{formatVnd(cart.subtotal)}</span>
              </div>
              <div className="flex items-center justify-between text-[#4A636C]">
                <span className="inline-flex items-center gap-1.5">
                  <Truck className="h-4 w-4 text-[var(--color-primary)]" />
                  <span>
                    Phí vận chuyển
                    {shippingQuote?.distanceKm != null
                      ? ` (${shippingQuote.distanceKm.toFixed(1)} km)`
                      : ''}
                  </span>
                </span>
                <span className="font-semibold text-[#12303A]">
                  {shippingFee === 0 ? 'Miễn phí' : formatVnd(shippingFee)}
                </span>
              </div>
              {nameTagFee > 0 && (
                <div className="space-y-0.5 text-[#12303A]">
                  <div className="flex justify-between">
                    <span>{NAME_TAG_LABELS[nameTagType]}</span>
                    <span className="font-semibold">+{formatVnd(nameTagFee)}</span>
                  </div>
                  <p className="text-[11px] text-[#4A636C]">
                    {[
                      nameTagBossName.trim() ? `Boss: ${nameTagBossName.trim()}` : null,
                      nameTagSenName.trim() ? `Sen: ${nameTagSenName.trim()}` : null,
                    ]
                      .filter(Boolean)
                      .join(' · ') || 'Nhập tên khắc thẻ ở mục bên trái'}
                  </p>
                </div>
              )}
              {memberDiscount > 0 && (
                <div className="flex justify-between text-[#0B6B6A]">
                  <span>
                    Ưu đãi thành viên {memberTierLabel} (-{memberDiscountPercent}%)
                  </span>
                  <span className="font-semibold">-{formatVnd(memberDiscount)}</span>
                </div>
              )}
              {discount > 0 && appliedVoucher && (
                <div className="flex justify-between text-[#0B6B6A]">
                  <span>Giảm giá đơn hàng ({appliedVoucher.code})</span>
                  <span className="font-semibold">-{formatVnd(discount)}</span>
                </div>
              )}
              {shippingDiscount > 0 && appliedShippingVoucher && (
                <div className="flex justify-between text-[#0B6B6A]">
                  <span>Giảm phí vận chuyển ({appliedShippingVoucher.code})</span>
                  <span className="font-semibold">-{formatVnd(shippingDiscount)}</span>
                </div>
              )}
              <div className="flex justify-between border-t border-[#12303A]/10 pt-3 text-base font-bold text-[#12303A]">
                <span>Tổng thanh toán</span>
                <span className="text-[var(--color-primary)]">{formatVnd(total)}</span>
              </div>
            </div>

            <button
              type="submit"
              disabled={checkoutMutation.isPending || redirecting}
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white disabled:opacity-60"
            >
              {checkoutMutation.isPending || redirecting
                ? 'Đang xử lý đơn hàng...'
                : paymentMethod === 'PAYOS'
                  ? 'Đặt hàng & Thanh toán PayOS'
                  : 'Đặt hàng'}
            </button>
          </div>
        </aside>
      </form>
    </div>
  )
}
