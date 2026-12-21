import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  CreditCard,
  MapPin,
  Package,
  RefreshCw,
  XCircle,
} from 'lucide-react'
import { browserNavigation } from '../lib/api'
import { orderApi } from '../lib/orderApi'
import { paymentApi } from '../lib/paymentApi'
import { formatVnd } from '../types/catalog'
import {
  formatDateTimeVi,
  getCommerceErrorMessage,
  LATEST_PAYMENT_STATUS_LABELS,
  ORDER_STATUS_BADGE_CLASSES,
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  PAYMENT_STATUS_BADGE_CLASSES,
  PAYMENT_STATUS_LABELS,
} from '../types/commerce'

export function OrderDetailPage() {
  const { code = '' } = useParams()
  const queryClient = useQueryClient()
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const orderQuery = useQuery({
    queryKey: ['order', code],
    queryFn: () => orderApi.getOrder(code),
    enabled: Boolean(code),
  })

  const cancelMutation = useMutation({
    mutationFn: () => orderApi.cancelOrder(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['order', code], updated)
      queryClient.invalidateQueries({ queryKey: ['orders'] })
      setActionErr(null)
      setActionMsg('Đơn hàng đã được hủy và tồn kho đã được hoàn lại.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể hủy đơn hàng.'))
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
              onClick={() => cancelMutation.mutate()}
              className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] hover:bg-[#FFE3DA] disabled:opacity-60"
            >
              <XCircle className="h-4 w-4" />
              <span>{cancelMutation.isPending ? 'Đang hủy...' : 'Hủy đơn hàng'}</span>
            </button>
          )}
        </div>
      </div>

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
          {order.discount > 0 && (
            <div className="flex justify-between text-[#4A636C]">
              <span>Giảm giá</span>
              <span className="font-semibold text-[#0E7C7B]">-{formatVnd(order.discount)}</span>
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
