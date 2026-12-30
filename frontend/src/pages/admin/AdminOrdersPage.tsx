import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CheckCircle2,
  ClipboardList,
  CreditCard,
  Eye,
  FileDown,
  MapPin,
  Printer,
  Search,
  Store,
  X,
} from 'lucide-react'
import { AdminVietQrRefundBox } from '../../components/AdminVietQrRefundBox'
import { CenterModal } from '../../components/CenterModal'
import { DeliveryFailureAlert } from '../../components/DeliveryFailureAlert'
import { downloadOrderInvoicePdf, printOrderInvoice } from '../../lib/invoicePdf'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import { useAuthStore } from '../../stores/authStore'
import { formatVnd } from '../../types/catalog'
import { MEMBERSHIP_TIER_LABELS } from '../../types/auth'
import {
  formatDateTimeVi,
  getCommerceErrorMessage,
  LATEST_PAYMENT_STATUS_LABELS,
  ORDER_CHANNEL_LABELS,
  ORDER_STATUS_BADGE_CLASSES,
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  PAYMENT_STATUS_BADGE_CLASSES,
  PAYMENT_STATUS_LABELS,
  type OrderStatus,
  type PaymentMethod,
} from '../../types/commerce'

const PAGE_SIZE = 20

interface NextAction {
  status: OrderStatus
  label: string
  tone: 'primary' | 'danger'
  adminOnly?: boolean
}

const ADMIN_NEXT_ACTIONS: Partial<Record<OrderStatus, NextAction[]>> = {
  CONFIRMED: [
    { status: 'PROCESSING', label: 'Chuẩn bị hàng', tone: 'primary' },
    { status: 'CANCELLED', label: 'Hủy đơn', tone: 'danger' },
  ],
  PROCESSING: [
    {
      status: 'READY_FOR_SHIPPING',
      label: 'Chuẩn bị xong (Chờ Shipper)',
      tone: 'primary',
    },
    { status: 'CANCELLED', label: 'Hủy đơn', tone: 'danger' },
  ],
  READY_FOR_SHIPPING: [
    { status: 'SHIPPING', label: 'Giao hàng', tone: 'primary', adminOnly: true },
    { status: 'CANCELLED', label: 'Hủy đơn', tone: 'danger' },
  ],
  SHIPPING: [
    { status: 'COMPLETED', label: 'Hoàn thành', tone: 'primary', adminOnly: true },
  ],
  DELIVERY_FAILED: [
    { status: 'SHIPPING', label: 'Giao lại', tone: 'primary', adminOnly: true },
    { status: 'CANCELLED', label: 'Hủy & Hoàn kho', tone: 'danger' },
  ],
}

export function AdminOrdersPage() {
  const queryClient = useQueryClient()
  const currentUser = useAuthStore((state) => state.user)
  const isAdmin = currentUser?.role === 'ADMIN'

  const [searchParams] = useSearchParams()
  const codeFromQuery = searchParams.get('code')

  const [searchText, setSearchText] = useState('')
  const [statusFilter, setStatusFilter] = useState<OrderStatus | ''>('')
  const [paymentFilter, setPaymentFilter] = useState<PaymentMethod | ''>('')
  const [page, setPage] = useState(0)
  const [selectedCode, setSelectedCode] = useState<string | null>(codeFromQuery)

  useEffect(() => {
    if (codeFromQuery) {
      setSelectedCode(codeFromQuery)
    }
  }, [codeFromQuery])
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const ordersQuery = useQuery({
    queryKey: [
      'admin',
      'orders',
      { q: searchText, status: statusFilter, paymentMethod: paymentFilter, page },
    ],
    queryFn: () =>
      orderApi.listAdminOrders({
        q: searchText,
        status: statusFilter,
        paymentMethod: paymentFilter,
        page,
        size: PAGE_SIZE,
      }),
  })

  const detailQuery = useQuery({
    queryKey: ['admin', 'order', selectedCode],
    queryFn: () => orderApi.getAdminOrder(selectedCode!),
    enabled: Boolean(selectedCode),
  })

  const statusMutation = useMutation({
    mutationFn: ({ code, status }: { code: string; status: OrderStatus }) =>
      orderApi.updateAdminOrderStatus(code, status),
    onSuccess: (updated) => {
      queryClient.setQueryData(['admin', 'order', updated.code], updated)
      queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] })
      queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(
        `Đơn hàng ${updated.code} đã chuyển sang trạng thái "${ORDER_STATUS_LABELS[updated.status]}".`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể cập nhật trạng thái đơn hàng.'))
    },
  })

  const refundMutation = useMutation({
    mutationFn: (paymentId: number) => paymentApi.confirmManualRefund(paymentId),
    onSuccess: (payment) => {
      const targetCode = payment.orderCode ?? selectedCode
      if (targetCode) {
        queryClient.invalidateQueries({ queryKey: ['admin', 'order', targetCode] })
      }
      queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] })
      queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(`Đã xác nhận hoàn tiền thủ công cho giao dịch ${payment.txnRef}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể xác nhận hoàn tiền thủ công.'))
    },
  })

  const confirmPosTransferMutation = useMutation({
    mutationFn: (code: string) => orderApi.confirmPosBankTransfer(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['admin', 'order', updated.code], updated)
      queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] })
      queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(`Đã xác nhận chuyển khoản tại quầy cho đơn ${updated.code}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể xác nhận chuyển khoản tại quầy.'))
    },
  })

  const cancelPosMutation = useMutation({
    mutationFn: (code: string) => orderApi.cancelPosOrder(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['admin', 'order', updated.code], updated)
      queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] })
      queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(`Đã hủy đơn chờ tại quầy ${updated.code} và hoàn trả tồn kho.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể hủy đơn chờ tại quầy.'))
    },
  })

  const orders = ordersQuery.data?.items ?? []
  const meta = ordersQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1
  const detail = detailQuery.data ?? null
  const nextActions = detail
    ? (ADMIN_NEXT_ACTIONS[detail.status] ?? []).filter((act) => !act.adminOnly || isAdmin)
    : []
  const canConfirmRefund =
    isAdmin &&
    detail !== null &&
    detail.latestPaymentStatus === 'REFUND_PENDING' &&
    detail.latestPaymentId !== null

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <ClipboardList className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Quản lý đơn hàng</h1>
            <p className="text-sm text-[#4A636C]">
              Theo dõi đơn online, đơn bán tại quầy và xử lý vận chuyển ({currentUser?.role})
            </p>
          </div>
        </div>

        <Link
          to="/admin/pos"
          className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
        >
          <Store className="h-4 w-4" />
          <span>Bán hàng tại quầy (POS)</span>
        </Link>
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

      {/* Filters */}
      <section className="flex flex-wrap items-center gap-3 rounded-2xl border border-[#12303A]/10 bg-white p-4">
        <div className="relative min-w-[220px] flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
          <input
            type="search"
            aria-label="Tìm kiếm đơn hàng"
            value={searchText}
            onChange={(e) => {
              setSearchText(e.target.value)
              setPage(0)
            }}
            placeholder="Tìm theo mã đơn, tên hoặc SĐT người nhận..."
            className="h-10 w-full rounded-xl border border-[#12303A]/15 pr-3 pl-9 text-sm"
          />
        </div>

        <select
          aria-label="Lọc trạng thái đơn hàng"
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value as OrderStatus | '')
            setPage(0)
          }}
          className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
        >
          <option value="">Tất cả trạng thái</option>
          {(Object.keys(ORDER_STATUS_LABELS) as OrderStatus[]).map((st) => (
            <option key={st} value={st}>
              {ORDER_STATUS_LABELS[st]}
            </option>
          ))}
        </select>

        <select
          aria-label="Lọc phương thức thanh toán"
          value={paymentFilter}
          onChange={(e) => {
            setPaymentFilter(e.target.value as PaymentMethod | '')
            setPage(0)
          }}
          className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
        >
          <option value="">Tất cả phương thức</option>
          <option value="COD">COD</option>
          <option value="PAYOS">Chuyển khoản / PayOS (VietQR)</option>
          <option value="CASH">Tiền mặt tại quầy</option>
        </select>
      </section>

      {/* Preparation & Refund Highlight Legend */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[#FCA5A5]/60 bg-[#FEF2F2] px-4 py-2.5 text-xs text-[#991B1B]">
        <span className="font-semibold">
          Các đơn hàng tô nền đỏ nhạt là đơn mới / đang chuẩn bị chưa xong hoặc giao dịch cần hoàn tiền.
        </span>
        <div className="flex flex-wrap items-center gap-3 font-bold">
          <span>
            {orders.filter((o) => o.status === 'CONFIRMED' || o.status === 'PROCESSING').length} đơn
            trong trang này cần chuẩn bị
          </span>
          {orders.some((o) => o.refundPending) && (
            <span className="rounded-full bg-[#FEE2E2] px-2.5 py-0.5 text-[#B91C1C]">
              {orders.filter((o) => o.refundPending).length} đơn cần hoàn tiền
            </span>
          )}
        </div>
      </div>

      {/* Order List */}
      {ordersQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách đơn hàng...
        </div>
      ) : ordersQuery.isError ? (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          {getCommerceErrorMessage(ordersQuery.error, 'Không thể tải danh sách đơn hàng quản trị.')}
        </div>
      ) : orders.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center text-sm font-semibold text-[#4A636C]">
          Không có đơn hàng nào phù hợp.
        </div>
      ) : (
        <div className="space-y-3">
          {orders.map((order) => {
            const selected = selectedCode === order.code
            const needsPreparation =
              order.status === 'CONFIRMED' || order.status === 'PROCESSING'
            const needsRefund = Boolean(order.refundPending)
            const highlighted = needsPreparation || needsRefund
            return (
              <article
                key={order.id}
                data-needs-preparation={needsPreparation ? 'true' : 'false'}
                data-needs-refund={needsRefund ? 'true' : 'false'}
                className={`rounded-3xl border p-5 shadow-xs transition-colors ${
                  highlighted
                    ? selected
                      ? 'border-[#DC2626] bg-[#FEF2F2] ring-2 ring-[#DC2626]/40'
                      : 'border-[#FCA5A5] bg-[#FEF2F2]'
                    : selected
                      ? 'border-[var(--color-primary)] bg-white ring-1 ring-[var(--color-primary)]'
                      : 'border-[#12303A]/10 bg-white'
                }`}
              >
                <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-sm font-bold text-[#12303A]">
                        {order.code}
                      </span>
                      {order.status === 'CONFIRMED' && (
                        <span className="rounded-full bg-[#FEE2E2] px-2.5 py-0.5 text-[11px] font-bold text-[#B91C1C]">
                          Cần chuẩn bị hàng
                        </span>
                      )}
                      {order.status === 'PROCESSING' && (
                        <span className="rounded-full bg-[#FFEDD5] px-2.5 py-0.5 text-[11px] font-bold text-[#C2410C]">
                          Đang chuẩn bị (chưa xong)
                        </span>
                      )}
                      {needsRefund && (
                        <span className="rounded-full bg-[#FEE2E2] px-2.5 py-0.5 text-[11px] font-bold text-[#B91C1C]">
                          Cần hoàn tiền
                        </span>
                      )}
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          ORDER_STATUS_BADGE_CLASSES[order.status]
                        }`}
                      >
                        {ORDER_STATUS_LABELS[order.status]}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                          PAYMENT_STATUS_BADGE_CLASSES[order.paymentStatus]
                        }`}
                      >
                        {PAYMENT_STATUS_LABELS[order.paymentStatus]}
                      </span>
                      {order.orderChannel === 'POS' && (
                        <span className="rounded-full bg-[#E6F4F3] px-2.5 py-0.5 text-[11px] font-bold text-[#0B6B6A]">
                          {ORDER_CHANNEL_LABELS.POS}
                        </span>
                      )}
                    </div>
                    <p className="text-xs text-[#4A636C]">
                      {order.receiverName} ({order.receiverPhone}) ·{' '}
                      {PAYMENT_METHOD_LABELS[order.paymentMethod]} · {order.itemCount} sản phẩm ·{' '}
                      {formatDateTimeVi(order.createdAt)}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-3">
                    <span className="text-base font-bold text-[var(--color-primary)]">
                      {formatVnd(order.total)}
                    </span>
                    <button
                      type="button"
                      onClick={() =>
                        setSelectedCode((prev) => (prev === order.code ? null : order.code))
                      }
                      className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                    >
                      <Eye className="h-3.5 w-3.5" />
                      <span>Chi tiết</span>
                    </button>
                  </div>
                </div>
              </article>
            )
          })}
        </div>
      )}

      {/* Detail Modal */}
      <CenterModal
        open={Boolean(selectedCode)}
        onClose={() => setSelectedCode(null)}
        title={`Chi tiết đơn hàng #${selectedCode ?? ''}`}
        closeLabel="Đóng chi tiết"
        headerActions={
          detail ? (
            <>
              <button
                type="button"
                onClick={() => printOrderInvoice(detail)}
                className="inline-flex h-8 items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-3 text-xs font-semibold text-white hover:bg-[var(--color-primary-hover)]"
              >
                <Printer className="h-3.5 w-3.5" />
                <span>In hóa đơn</span>
              </button>
              <button
                type="button"
                onClick={() => downloadOrderInvoicePdf(detail)}
                className="inline-flex h-8 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
              >
                <FileDown className="h-3.5 w-3.5" />
                <span>Tải PDF</span>
              </button>
            </>
          ) : null
        }
      >

          {detailQuery.isLoading ? (
            <p className="text-sm text-[#4A636C]">Đang tải chi tiết đơn hàng...</p>
          ) : detailQuery.isError || !detail ? (
            <div role="alert" className="rounded-xl bg-[#FFF0EB] p-3 text-xs text-[#9A3412]">
              {getCommerceErrorMessage(detailQuery.error, 'Không thể tải chi tiết đơn hàng.')}
            </div>
          ) : (
            <div className="space-y-5">
              <div className="grid gap-4 md:grid-cols-2">
                <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-1.5 text-xs">
                  <div className="flex items-center gap-1.5 font-bold text-[#12303A]">
                    <MapPin className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Giao nhận</span>
                  </div>
                  <p className="font-bold text-[#12303A]">
                    {detail.receiverName} · {detail.receiverPhone}
                  </p>
                  <p className="text-[#4A636C]">{detail.shippingAddress}</p>
                  {detail.branchName && (
                    <p className="text-[#4A636C]">
                      Chi nhánh: <strong className="text-[#12303A]">{detail.branchName}</strong>
                      {detail.shippingDistanceKm != null
                        ? ` (${detail.shippingDistanceKm.toFixed(1)} km)`
                        : ''}
                    </p>
                  )}
                  {detail.shipperName && (
                    <p className="text-[#12303A]">
                      Shipper phụ trách: <strong>{detail.shipperName}</strong>
                      {detail.shipperPhone ? ` · ${detail.shipperPhone}` : ''}
                    </p>
                  )}
                  {detail.shipperAssignedAt && (
                    <p className="text-[#4A636C]">
                      Tiếp nhận giao lúc: {formatDateTimeVi(detail.shipperAssignedAt)}
                    </p>
                  )}
                  {detail.deliveredAt && (
                    <p className="font-semibold text-[#047857]">
                      Đã giao lúc: {formatDateTimeVi(detail.deliveredAt)}
                    </p>
                  )}
                  {detail.note && <p className="text-[#4A636C]">Ghi chú: {detail.note}</p>}
                </div>

                <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-1.5 text-xs">
                  <div className="flex items-center gap-1.5 font-bold text-[#12303A]">
                    <CreditCard className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Thanh toán &amp; Tổng tiền</span>
                  </div>
                  <p className="text-[#12303A]">
                    {PAYMENT_METHOD_LABELS[detail.paymentMethod]} ·{' '}
                    <strong>{PAYMENT_STATUS_LABELS[detail.paymentStatus]}</strong>
                  </p>
                  {detail.latestPaymentStatus && (
                    <p className="text-[#4A636C]">
                      Giao dịch:{' '}
                      <span className="font-mono font-semibold text-[#12303A]">
                        {detail.latestPaymentTxnRef ?? '—'}
                      </span>{' '}
                      ({LATEST_PAYMENT_STATUS_LABELS[detail.latestPaymentStatus]})
                    </p>
                  )}
                  <div className="space-y-1 border-t border-[#12303A]/10 pt-2">
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Tạm tính</span>
                      <span className="font-semibold text-[#12303A]">
                        {formatVnd(detail.subtotal)}
                      </span>
                    </div>
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Phí vận chuyển</span>
                      <span className="font-semibold text-[#12303A]">
                        {detail.shippingFee === 0 ? 'Miễn phí' : formatVnd(detail.shippingFee)}
                      </span>
                    </div>
                    {(detail.nameTagFee ?? 0) > 0 && (
                      <div className="space-y-0.5 text-[#12303A]">
                        <div className="flex justify-between">
                          <span>
                            Dịch vụ thẻ tên (
                            {detail.nameTagType === 'BOTH'
                              ? 'Boss & Sen'
                              : detail.nameTagType === 'BOSS'
                                ? 'Boss'
                                : 'Sen'}
                            )
                          </span>
                          <span className="font-semibold">
                            +{formatVnd(detail.nameTagFee ?? 0)}
                          </span>
                        </div>
                        <p className="text-[11px] font-semibold text-[#0B6B6A]">
                          {[
                            detail.nameTagBossName ? `Boss: ${detail.nameTagBossName}` : null,
                            detail.nameTagSenName ? `Sen: ${detail.nameTagSenName}` : null,
                          ]
                            .filter(Boolean)
                            .join(' · ')}
                        </p>
                      </div>
                    )}
                    {(detail.memberDiscount ?? 0) > 0 && (
                      <div className="flex justify-between text-[#0B6B6A]">
                        <span>
                          Ưu đãi thành viên{' '}
                          {detail.memberTier ? MEMBERSHIP_TIER_LABELS[detail.memberTier] : ''}
                        </span>
                        <span className="font-semibold">
                          -{formatVnd(detail.memberDiscount ?? 0)}
                        </span>
                      </div>
                    )}
                    {detail.discount > 0 && (
                      <div className="flex justify-between text-[#4A636C]">
                        <span>
                          Giảm giá{detail.voucherCode ? ` (${detail.voucherCode})` : ''}
                        </span>
                        <span className="font-semibold text-[#0B6B6A]">
                          -{formatVnd(detail.discount)}
                        </span>
                      </div>
                    )}
                    {(detail.shippingDiscount ?? 0) > 0 && (
                      <div className="flex justify-between text-[#4A636C]">
                        <span>
                          Giảm phí vận chuyển
                          {detail.shippingVoucherCode ? ` (${detail.shippingVoucherCode})` : ''}
                        </span>
                        <span className="font-semibold text-[#0B6B6A]">
                          -{formatVnd(detail.shippingDiscount ?? 0)}
                        </span>
                      </div>
                    )}
                    <div className="flex justify-between pt-1 text-sm font-bold text-[#12303A]">
                      <span>Tổng thanh toán</span>
                      <span className="text-[var(--color-primary)]">
                        {formatVnd(detail.total)}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-2">
                <h3 className="text-xs font-bold text-[#12303A] uppercase">Danh sách sản phẩm</h3>
                <div className="divide-y divide-[#12303A]/10 text-xs">
                  {detail.items.map((item) => (
                    <div key={item.id} className="flex items-center justify-between gap-2 py-2">
                      <div>
                        <span className="font-bold text-[#12303A]">{item.productName}</span> ·{' '}
                        <span>{item.variantName}</span>{' '}
                        <span className="font-mono text-[#4A636C]">({item.sku})</span>
                        <div className="text-[#4A636C]">
                          {formatVnd(item.unitPrice)} × {item.quantity}
                        </div>
                      </div>
                      <span className="font-bold text-[#12303A]">{formatVnd(item.lineTotal)}</span>
                    </div>
                  ))}
                </div>
              </div>

              {(detail.latestPaymentStatus === 'REFUND_PENDING' ||
                detail.latestPaymentStatus === 'REFUNDED') && (
                <AdminVietQrRefundBox
                  paymentStatus={detail.latestPaymentStatus}
                  refundBankInfo={detail.latestRefundBankInfo}
                  refundedAt={detail.latestPaymentRefundedAt}
                  amount={detail.total}
                  referenceCode={detail.code}
                />
              )}

              {detail.status === 'READY_FOR_SHIPPING' && (
                <div className="rounded-2xl border border-[#F59E0B]/30 bg-[#FEF3C7]/60 px-4 py-3 text-xs font-medium text-[#92400E]">
                  Đơn hàng đã đóng gói xong, đang chờ nhân viên giao hàng (SHIPPER) tiếp nhận.
                </div>
              )}

              {(detail.deliveryFailureReason || detail.status === 'DELIVERY_FAILED') && (
                <DeliveryFailureAlert
                  reason={detail.deliveryFailureReason}
                  failedAt={detail.deliveryFailedAt}
                  attemptCount={detail.deliveryAttemptCount}
                  guidance="Có thể giao lại (Shipper/Admin) hoặc bấm Hủy & Hoàn kho (đơn PayOS đã thanh toán sẽ chuyển sang chờ hoàn tiền)."
                />
              )}

              <div className="flex flex-wrap items-center gap-2.5">
                {detail.orderChannel === 'POS' &&
                  detail.status === 'PENDING_PAYMENT' &&
                  detail.paymentMethod === 'PAYOS' && (
                    <>
                      <button
                        type="button"
                        disabled={confirmPosTransferMutation.isPending}
                        onClick={() => confirmPosTransferMutation.mutate(detail.code)}
                        className="btn-press inline-flex h-10 items-center rounded-xl bg-[#047857] px-4 text-xs font-semibold text-white disabled:opacity-50"
                      >
                        {confirmPosTransferMutation.isPending
                          ? 'Đang xác nhận...'
                          : 'Xác nhận đã nhận chuyển khoản'}
                      </button>
                      <button
                        type="button"
                        disabled={cancelPosMutation.isPending}
                        onClick={() => cancelPosMutation.mutate(detail.code)}
                        className="inline-flex h-10 items-center rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] disabled:opacity-50"
                      >
                        Hủy đơn tại quầy
                      </button>
                    </>
                  )}

                {nextActions.map((act) => (
                  <button
                    key={act.status}
                    type="button"
                    disabled={statusMutation.isPending}
                    onClick={() =>
                      statusMutation.mutate({ code: detail.code, status: act.status })
                    }
                    className={
                      act.tone === 'danger'
                        ? 'inline-flex h-10 items-center rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] disabled:opacity-50'
                        : 'btn-press inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-50'
                    }
                  >
                    {act.label}
                  </button>
                ))}

                {canConfirmRefund && (
                  <button
                    type="button"
                    disabled={refundMutation.isPending}
                    onClick={() => refundMutation.mutate(detail.latestPaymentId!)}
                    className="btn-press inline-flex h-10 items-center rounded-xl bg-[#12303A] px-4 text-xs font-semibold text-white disabled:opacity-50"
                  >
                    {refundMutation.isPending
                      ? 'Đang xác nhận...'
                      : 'Xác nhận đã hoàn tiền'}
                  </button>
                )}
              </div>
            </div>
          )}
      </CenterModal>

      {totalPages > 1 && (
        <div className="flex items-center justify-between rounded-2xl border border-[#12303A]/10 bg-white px-4 py-3 text-xs">
          <span>
            Trang {page + 1} / {totalPages} ({meta?.total ?? 0} đơn hàng)
          </span>
          <div className="flex gap-2">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang trước
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang sau
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
