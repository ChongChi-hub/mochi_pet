import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, ArrowRight, Package, ShoppingBag } from 'lucide-react'
import { orderApi } from '../../lib/orderApi'
import { formatVnd } from '../../types/catalog'
import {
  formatDateTimeVi,
  getCommerceErrorMessage,
  ORDER_STATUS_BADGE_CLASSES,
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  PAYMENT_STATUS_BADGE_CLASSES,
  PAYMENT_STATUS_LABELS,
  type OrderStatus,
} from '../../types/commerce'

const PAGE_SIZE = 10

const STATUS_TABS: Array<{ value: OrderStatus | ''; label: string }> = [
  { value: '', label: 'Tất cả' },
  { value: 'PENDING_PAYMENT', label: ORDER_STATUS_LABELS.PENDING_PAYMENT },
  { value: 'CONFIRMED', label: ORDER_STATUS_LABELS.CONFIRMED },
  { value: 'PROCESSING', label: ORDER_STATUS_LABELS.PROCESSING },
  { value: 'READY_FOR_SHIPPING', label: ORDER_STATUS_LABELS.READY_FOR_SHIPPING },
  { value: 'SHIPPING', label: ORDER_STATUS_LABELS.SHIPPING },
  { value: 'DELIVERY_FAILED', label: ORDER_STATUS_LABELS.DELIVERY_FAILED },
  { value: 'COMPLETED', label: ORDER_STATUS_LABELS.COMPLETED },
  { value: 'CANCELLED', label: ORDER_STATUS_LABELS.CANCELLED },
]

export function OrdersPage() {
  const [statusFilter, setStatusFilter] = useState<OrderStatus | ''>('')
  const [page, setPage] = useState(0)

  const ordersQuery = useQuery({
    queryKey: ['orders', { status: statusFilter, page }],
    queryFn: () => orderApi.listOrders({ status: statusFilter, page, size: PAGE_SIZE }),
  })

  const orders = ordersQuery.data?.items ?? []
  const meta = ordersQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Package className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Đơn hàng của tôi</h1>
            <p className="text-sm text-[#4A636C]">
              Theo dõi trạng thái xử lý, thanh toán và vận chuyển đơn hàng Mochi Pet.
            </p>
          </div>
        </div>
      </div>

      {/* Status Tabs */}
      <div className="flex flex-wrap gap-2">
        {STATUS_TABS.map((tab) => {
          const active = statusFilter === tab.value
          return (
            <button
              key={tab.value || 'ALL'}
              type="button"
              onClick={() => {
                setStatusFilter(tab.value)
                setPage(0)
              }}
              className={`rounded-full px-4 py-1.5 text-xs font-semibold transition-colors ${
                active
                  ? 'bg-[var(--color-primary)] text-white'
                  : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
              }`}
            >
              {tab.label}
            </button>
          )
        })}
      </div>

      {ordersQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách đơn hàng...
        </div>
      ) : ordersQuery.isError ? (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>
            {getCommerceErrorMessage(ordersQuery.error, 'Không thể tải danh sách đơn hàng.')}
          </span>
        </div>
      ) : orders.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-white p-12 text-center">
          <ShoppingBag className="mx-auto h-10 w-10 text-[var(--color-primary)] opacity-70" />
          <p className="mt-3 text-sm font-semibold text-[#4A636C]">
            Bạn chưa có đơn hàng nào ở trạng thái này.
          </p>
          <Link
            to="/products"
            className="btn-press mt-5 inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
          >
            Mua sắm ngay
          </Link>
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((order) => (
            <article
              key={order.id}
              className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs transition-shadow hover:shadow-sm"
            >
              <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-sm font-bold text-[#12303A]">
                      {order.code}
                    </span>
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
                  </div>
                  <p className="text-xs text-[#4A636C]">
                    Đặt lúc {formatDateTimeVi(order.createdAt)} ·{' '}
                    {PAYMENT_METHOD_LABELS[order.paymentMethod]} · {order.itemCount} sản phẩm
                  </p>
                  <p className="text-xs text-[#4A636C]">
                    Người nhận: <span className="font-semibold text-[#12303A]">{order.receiverName}</span>{' '}
                    ({order.receiverPhone})
                  </p>
                  {order.shipperName && (
                    <p className="text-xs text-[#0B6B6A]">
                      Shipper giao hàng: <span className="font-semibold">{order.shipperName}</span>
                      {order.shipperPhone ? ` · ${order.shipperPhone}` : ''}
                    </p>
                  )}
                  {order.status === 'DELIVERY_FAILED' && order.deliveryFailureReason && (
                    <p className="text-xs font-medium text-[#9A3412]">
                      Lý do giao chưa thành công: {order.deliveryFailureReason}
                    </p>
                  )}
                </div>

                <div className="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
                  <p className="text-lg font-bold text-[var(--color-primary)]">
                    {formatVnd(order.total)}
                  </p>
                  <Link
                    to={`/orders/${order.code}`}
                    className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                  >
                    <span>Xem chi tiết</span>
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Link>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}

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
