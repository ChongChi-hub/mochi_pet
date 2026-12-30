import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  CreditCard,
  Landmark,
  MapPin,
  Package,
  RefreshCw,
  XCircle,
} from 'lucide-react'
import { DeliveryFailureAlert } from '../../components/DeliveryFailureAlert'
import { OrderTrackingMapSection } from '../../components/OrderTrackingMapSection'
import { RefundBankForm } from '../../components/RefundBankForm'
import { useWebSocketSubscription } from '../../contexts/WebSocketContext'
import { browserNavigation } from '../../lib/api'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import { formatVnd } from '../../types/catalog'
import { MEMBERSHIP_TIER_LABELS } from '../../types/auth'
import {
  formatDateTimeVi,
  getCommerceErrorMessage,
  LATEST_PAYMENT_STATUS_LABELS,
  ORDER_STATUS_BADGE_CLASSES,
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  PAYMENT_STATUS_BADGE_CLASSES,
  PAYMENT_STATUS_LABELS,
  type OrderDetailResponse,
  type OrderLocationPayload,
  type RefundBankInfoRequest,
} from '../../types/commerce'

export function OrderDetailPage() {
  const { code = '' } = useParams()
  const queryClient = useQueryClient()
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [showCancelRefundForm, setShowCancelRefundForm] = useState(false)
  const [editingRefundBank, setEditingRefundBank] = useState(false)
  const [liveLocation, setLiveLocation] = useState<OrderLocationPayload | null>(null)

  useEffect(() => {
    setLiveLocation(null)
  }, [code])

  const orderQuery = useQuery({
    queryKey: ['order', code],
    queryFn: () => orderApi.getOrder(code),
    enabled: Boolean(code),
  })

  const activeOrderStatus = orderQuery.data?.status

  useWebSocketSubscription<OrderLocationPayload>(
    code ? `/user/queue/orders/${code}/location` : null,
    (payload) => {
      if (!payload || payload.orderCode !== code) {
        return
      }
      setLiveLocation(payload)
      queryClient.setQueryData<OrderDetailResponse>(['order', code], (prev) =>
        prev
          ? {
              ...prev,
              shipperLat: payload.latitude,
              shipperLng: payload.longitude,
              shipperCurrentRoad: payload.currentRoad ?? prev.shipperCurrentRoad,
              shipperLocationUpdatedAt: payload.updatedAt,
            }
          : prev,
      )
    },
    Boolean(code && activeOrderStatus === 'SHIPPING'),
  )

  const cancelMutation = useMutation({
    mutationFn: (refundBankInfo?: RefundBankInfoRequest) =>
      refundBankInfo ? orderApi.cancelOrder(code, refundBankInfo) : orderApi.cancelOrder(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['order', code], updated)
      queryClient.invalidateQueries({ queryKey: ['orders'] })
      setShowCancelRefundForm(false)
      setActionErr(null)
      setActionMsg(
        updated.latestPaymentStatus === 'REFUND_PENDING'
          ? 'Đơn hàng đã được hủy và thông tin tài khoản nhận hoàn tiền đã được ghi nhận. Quản trị viên sẽ chuyển khoản hoàn tiền sớm nhất.'
          : 'Đơn hàng đã được hủy và tồn kho đã được hoàn lại.',
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể hủy đơn hàng.'))
    },
  })

  const submitRefundBankMutation = useMutation({
    mutationFn: ({
      paymentId,
      payload,
    }: {
      paymentId: number
      payload: RefundBankInfoRequest
    }) => paymentApi.submitRefundBankInfo(paymentId, payload),
    onSuccess: (updatedPayment) => {
      queryClient.setQueryData<OrderDetailResponse>(['order', code], (prev) =>
        prev
          ? {
              ...prev,
              latestRefundBankInfo: updatedPayment.refundBankInfo ?? prev.latestRefundBankInfo,
            }
          : prev,
      )
      queryClient.invalidateQueries({ queryKey: ['order', code] })
      queryClient.invalidateQueries({ queryKey: ['orders'] })
      setEditingRefundBank(false)
      setActionErr(null)
      setActionMsg('Đã lưu thông tin tài khoản nhận hoàn tiền.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể cập nhật thông tin tài khoản nhận hoàn tiền.'),
      )
    },
  })

  const retryPayosMutation = useMutation({
    mutationFn: (orderCode: string) => paymentApi.createPayosPayment(orderCode),
    onSuccess: (res) => {
      browserNavigation.assign(res.checkoutUrl)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể khởi tạo lại thanh toán PayOS.'))
      queryClient.invalidateQueries({ queryKey: ['order', code] })
      queryClient.invalidateQueries({ queryKey: ['orders'] })
    },
  })

  if (orderQuery.isLoading) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải chi tiết đơn hàng...
        </div>
      </div>
    )
  }

  if (orderQuery.isError || !orderQuery.data) {
    return (
      <div className="mx-auto max-w-4xl space-y-4 px-4 py-12 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{getCommerceErrorMessage(orderQuery.error, 'Không tìm thấy đơn hàng.')}</span>
        </div>
        <Link
          to="/orders"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[var(--color-primary)] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại danh sách đơn hàng
        </Link>
      </div>
    )
  }

  const order = orderQuery.data
  const canRetryPayos = order.paymentMethod === 'PAYOS' && order.status === 'PENDING_PAYMENT'
  const requiresBankInfoOnCancel = order.paymentStatus === 'PAID'

  const handleCancelClick = () => {
    setActionErr(null)
    if (requiresBankInfoOnCancel) {
      setShowCancelRefundForm((prev) => !prev)
      return
    }
    cancelMutation.mutate(undefined)
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <Link
        to="/orders"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#4A636C] hover:text-[var(--color-primary)]"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại đơn hàng của tôi
      </Link>

      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-4 rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs">
        <div className="space-y-2">
          <div className="flex flex-wrap items-center gap-2.5">
            <h1 className="font-mono text-xl font-bold text-[#12303A] sm:text-2xl">
              Đơn hàng #{order.code}
            </h1>
            <span
              className={`rounded-full px-3 py-1 text-xs font-bold ${
                ORDER_STATUS_BADGE_CLASSES[order.status]
              }`}
            >
              {ORDER_STATUS_LABELS[order.status]}
            </span>
            <span
              className={`rounded-full px-3 py-1 text-xs font-semibold ${
                PAYMENT_STATUS_BADGE_CLASSES[order.paymentStatus]
              }`}
            >
              {PAYMENT_STATUS_LABELS[order.paymentStatus]}
            </span>
          </div>
          <p className="text-xs text-[#4A636C]">
            Ngày tạo: {formatDateTimeVi(order.createdAt)} · Cập nhật:{' '}
            {formatDateTimeVi(order.updatedAt)}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {canRetryPayos && (
            <button
              type="button"
              disabled={retryPayosMutation.isPending}
              onClick={() => retryPayosMutation.mutate(order.code)}
              className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-60"
            >
              <RefreshCw className="h-4 w-4" />
              <span>
                {retryPayosMutation.isPending
                  ? 'Đang chuyển hướng...'
                  : 'Thanh toán lại qua PayOS'}
              </span>
            </button>
          )}

          {order.canCancel && (
            <button
              type="button"
              disabled={cancelMutation.isPending}
              onClick={handleCancelClick}
              className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] hover:bg-[#FFE3DA] disabled:opacity-60"
            >
              <XCircle className="h-4 w-4" />
              <span>{cancelMutation.isPending ? 'Đang hủy...' : 'Hủy đơn hàng'}</span>
            </button>
          )}
        </div>
      </div>

      {order.canCancel && requiresBankInfoOnCancel && showCancelRefundForm && (
        <RefundBankForm
          title="Nhập tài khoản ngân hàng để hủy đơn & nhận hoàn tiền"
          description="Đơn hàng này đã được thanh toán qua PayOS. Vui lòng cung cấp tài khoản ngân hàng để Quản trị viên quét mã VietQR hoàn lại số tiền đã thanh toán."
          submitLabel="Xác nhận hủy & gửi STK"
          cancelLabel="Đóng"
          isSubmitting={cancelMutation.isPending}
          onCancel={() => setShowCancelRefundForm(false)}
          onSubmit={(payload) => cancelMutation.mutate(payload)}
        />
      )}

      {actionMsg && (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface)] p-4 text-sm font-medium text-[#12303A]"
        >
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
          <span>{actionMsg}</span>
        </div>
      )}

      {actionErr && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{actionErr}</span>
        </div>
      )}

      {(order.status === 'DELIVERY_FAILED' || order.deliveryFailureReason) && (
        <DeliveryFailureAlert
          reason={order.deliveryFailureReason}
          failedAt={order.deliveryFailedAt}
          attemptCount={order.deliveryAttemptCount}
          guidance="Shop/Shipper sẽ liên hệ giao lại hoặc hỗ trợ hủy đơn (và hoàn tiền nếu đã thanh toán PayOS)."
        />
      )}

      <div className="grid gap-6 md:grid-cols-2">
        {/* Shipping Info */}
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-2.5">
          <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
            <MapPin className="h-4 w-4 text-[var(--color-primary)]" />
            <h2>Thông tin nhận hàng</h2>
          </div>
          <p className="text-sm font-bold text-[#12303A]">
            {order.receiverName} · {order.receiverPhone}
          </p>
          <p className="text-sm text-[#4A636C]">{order.shippingAddress}</p>
          {order.branchName && (
            <p className="text-xs text-[#4A636C]">
              Chi nhánh xử lý: <strong className="text-[#12303A]">{order.branchName}</strong>
              {order.shippingDistanceKm != null
                ? ` (${order.shippingDistanceKm.toFixed(1)} km)`
                : ''}
            </p>
          )}
          {order.shipperName && (
            <div className="rounded-xl bg-[var(--color-surface-alt)] p-3 text-xs text-[#12303A] space-y-0.5">
              <p>
                Nhân viên giao hàng (Shipper): <strong>{order.shipperName}</strong>
              </p>
              {order.shipperPhone && (
                <p>
                  SĐT liên hệ Shipper:{' '}
                  <a
                    href={`tel:${order.shipperPhone}`}
                    className="font-semibold text-[var(--color-primary)] hover:underline"
                  >
                    {order.shipperPhone}
                  </a>
                </p>
              )}
              {order.shipperAssignedAt && (
                <p className="text-[#4A636C]">
                  Tiếp nhận giao lúc: {formatDateTimeVi(order.shipperAssignedAt)}
                </p>
              )}
              {order.deliveredAt && (
                <p className="font-semibold text-[#047857]">
                  Đã giao hàng lúc: {formatDateTimeVi(order.deliveredAt)}
                </p>
              )}
            </div>
          )}
          {order.note && (
            <p className="rounded-xl bg-[#FAFCFC] p-3 text-xs text-[#4A636C]">
              <strong className="text-[#12303A]">Ghi chú: </strong>
              {order.note}
            </p>
          )}
        </section>

        {/* Payment Info */}
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-2.5">
          <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
            <CreditCard className="h-4 w-4 text-[var(--color-primary)]" />
            <h2>Thông tin thanh toán</h2>
          </div>
          <p className="text-sm text-[#12303A]">
            Phương thức:{' '}
            <span className="font-bold">{PAYMENT_METHOD_LABELS[order.paymentMethod]}</span>
          </p>
          <p className="text-sm text-[#12303A]">
            Trạng thái thanh toán:{' '}
            <span className="font-bold">{PAYMENT_STATUS_LABELS[order.paymentStatus]}</span>
          </p>
          {order.latestPaymentStatus && (
            <p className="text-xs text-[#4A636C]">
              Giao dịch gần nhất:{' '}
              <span className="font-semibold text-[#12303A]">
                {LATEST_PAYMENT_STATUS_LABELS[order.latestPaymentStatus] ??
                  order.latestPaymentStatus}
              </span>
              {order.latestPaymentTxnRef ? ` (${order.latestPaymentTxnRef})` : ''}
            </p>
          )}
        </section>
      </div>

      {(order.status === 'SHIPPING' ||
        order.shippingLat != null ||
        order.shipperLat != null ||
        liveLocation != null) && (
        <OrderTrackingMapSection
          order={order}
          liveLocation={liveLocation}
          testId="customer-order-tracking-map"
        />
      )}

      {/* Refund Bank Info Section */}
      {order.latestPaymentStatus === 'REFUND_PENDING' && order.latestPaymentId && (
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2 text-base font-bold text-[#12303A]">
              <Landmark className="h-4 w-4 text-[var(--color-primary)]" />
              <h2>Thông tin tài khoản nhận hoàn tiền</h2>
            </div>
            {order.latestRefundBankInfo && !editingRefundBank && (
              <button
                type="button"
                onClick={() => setEditingRefundBank(true)}
                className="rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-1.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
              >
                Cập nhật tài khoản hoàn tiền
              </button>
            )}
          </div>

          {order.latestRefundBankInfo && !editingRefundBank ? (
            <div className="grid gap-3 rounded-2xl bg-[var(--color-surface-alt)] p-4 text-sm sm:grid-cols-3">
              <div>
                <p className="text-xs text-[#4A636C]">Ngân hàng</p>
                <p className="font-bold text-[#12303A]">
                  {order.latestRefundBankInfo.bankName} ({order.latestRefundBankInfo.bankCode})
                </p>
              </div>
              <div>
                <p className="text-xs text-[#4A636C]">Số tài khoản</p>
                <p className="font-mono font-bold text-[#12303A]">
                  {order.latestRefundBankInfo.accountNumber}
                </p>
              </div>
              <div>
                <p className="text-xs text-[#4A636C]">Tên chủ tài khoản</p>
                <p className="font-bold text-[#12303A]">
                  {order.latestRefundBankInfo.accountName}
                </p>
              </div>
              {order.latestRefundBankInfo.submittedAt && (
                <p className="text-xs text-[#4A636C] sm:col-span-3">
                  Đã gửi lúc: {formatDateTimeVi(order.latestRefundBankInfo.submittedAt)}
                </p>
              )}
            </div>
          ) : (
            <RefundBankForm
              initialValue={order.latestRefundBankInfo}
              title={
                order.latestRefundBankInfo
                  ? 'Cập nhật tài khoản nhận hoàn tiền'
                  : 'Cung cấp tài khoản nhận hoàn tiền'
              }
              submitLabel="Lưu tài khoản hoàn tiền"
              cancelLabel={order.latestRefundBankInfo ? 'Hủy' : undefined}
              onCancel={
                order.latestRefundBankInfo ? () => setEditingRefundBank(false) : undefined
              }
              isSubmitting={submitRefundBankMutation.isPending}
              onSubmit={(payload) =>
                submitRefundBankMutation.mutate({
                  paymentId: order.latestPaymentId!,
                  payload,
                })
              }
            />
          )}
        </section>
      )}

      {order.latestPaymentStatus === 'REFUNDED' && order.latestRefundBankInfo && (
        <section className="rounded-3xl border border-[#047857]/25 bg-[#ECFDF5] p-6 shadow-xs space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2 text-base font-bold text-[#047857]">
              <CheckCircle2 className="h-4 w-4 shrink-0" />
              <h2>Đã hoàn tiền về tài khoản</h2>
            </div>
            {order.latestPaymentRefundedAt && (
              <span className="text-xs font-semibold text-[#047857]">
                Hoàn tiền lúc: {formatDateTimeVi(order.latestPaymentRefundedAt)}
              </span>
            )}
          </div>
          <div className="grid gap-3 rounded-2xl bg-white p-4 text-sm sm:grid-cols-3">
            <div>
              <p className="text-xs text-[#4A636C]">Ngân hàng</p>
              <p className="font-bold text-[#12303A]">
                {order.latestRefundBankInfo.bankName} ({order.latestRefundBankInfo.bankCode})
              </p>
            </div>
            <div>
              <p className="text-xs text-[#4A636C]">Số tài khoản</p>
              <p className="font-mono font-bold text-[#12303A]">
                {order.latestRefundBankInfo.accountNumber}
              </p>
            </div>
            <div>
              <p className="text-xs text-[#4A636C]">Tên chủ tài khoản</p>
              <p className="font-bold text-[#12303A]">
                {order.latestRefundBankInfo.accountName}
              </p>
            </div>
          </div>
        </section>
      )}

      {/* Items & Breakdown */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
        <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
          <Package className="h-4 w-4 text-[var(--color-primary)]" />
          <h2>Sản phẩm trong đơn ({order.items.length})</h2>
        </div>

        <div className="divide-y divide-[#12303A]/10">
          {order.items.map((item) => (
            <div
              key={item.id}
              className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm"
            >
              <div>
                <p className="font-bold text-[#12303A]">{item.productName}</p>
                <p className="text-xs text-[#4A636C]">
                  {item.variantName} · SKU: <span className="font-mono">{item.sku}</span> ·{' '}
                  {formatVnd(item.unitPrice)} × {item.quantity}
                </p>
              </div>
              <p className="font-bold text-[#12303A]">{formatVnd(item.lineTotal)}</p>
            </div>
          ))}
        </div>

        <div className="space-y-2 border-t border-[#12303A]/10 pt-4 text-sm">
          <div className="flex justify-between text-[#4A636C]">
            <span>Tạm tính</span>
            <span className="font-semibold text-[#12303A]">{formatVnd(order.subtotal)}</span>
          </div>
          <div className="flex justify-between text-[#4A636C]">
            <span>Phí vận chuyển</span>
            <span className="font-semibold text-[#12303A]">
              {order.shippingFee === 0 ? 'Miễn phí' : formatVnd(order.shippingFee)}
            </span>
          </div>
          {(order.nameTagFee ?? 0) > 0 && (
            <div className="space-y-0.5 text-[#12303A]">
              <div className="flex justify-between">
                <span>
                  Dịch vụ thẻ tên (
                  {order.nameTagType === 'BOTH'
                    ? 'Boss & Sen'
                    : order.nameTagType === 'BOSS'
                      ? 'Boss'
                      : 'Sen'}
                  )
                </span>
                <span className="font-semibold">+{formatVnd(order.nameTagFee ?? 0)}</span>
              </div>
              <p className="text-xs text-[#4A636C]">
                {[
                  order.nameTagBossName ? `Tên Boss: ${order.nameTagBossName}` : null,
                  order.nameTagSenName ? `Tên Sen: ${order.nameTagSenName}` : null,
                ]
                  .filter(Boolean)
                  .join(' · ')}
              </p>
            </div>
          )}
          {(order.memberDiscount ?? 0) > 0 && (
            <div className="flex justify-between text-[#0B6B6A]">
              <span>
                Ưu đãi thành viên{' '}
                {order.memberTier ? MEMBERSHIP_TIER_LABELS[order.memberTier] : ''}
              </span>
              <span className="font-semibold">
                -{formatVnd(order.memberDiscount ?? 0)}
              </span>
            </div>
          )}
          {order.discount > 0 && (
            <div className="flex justify-between text-[#4A636C]">
              <span>
                Giảm giá{order.voucherCode ? ` (${order.voucherCode})` : ''}
              </span>
              <span className="font-semibold text-[#0B6B6A]">-{formatVnd(order.discount)}</span>
            </div>
          )}
          {(order.shippingDiscount ?? 0) > 0 && (
            <div className="flex justify-between text-[#4A636C]">
              <span>
                Giảm phí vận chuyển
                {order.shippingVoucherCode ? ` (${order.shippingVoucherCode})` : ''}
              </span>
              <span className="font-semibold text-[#0B6B6A]">
                -{formatVnd(order.shippingDiscount ?? 0)}
              </span>
            </div>
          )}
          <div className="flex justify-between border-t border-[#12303A]/10 pt-3 text-base font-bold text-[#12303A]">
            <span>Tổng thanh toán</span>
            <span className="text-[var(--color-primary)]">{formatVnd(order.total)}</span>
          </div>
        </div>
      </section>
    </div>
  )
}
