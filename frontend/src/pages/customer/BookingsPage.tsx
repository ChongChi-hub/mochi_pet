import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, CalendarCheck2, CalendarPlus, ChevronRight } from 'lucide-react'
import { bookingApi } from '../../lib/bookingApi'
import {
  BOOKING_STATUS_BADGE_CLASSES,
  BOOKING_STATUS_LABELS,
  formatBookingWindowVi,
  getBookingErrorMessage,
  SERVICE_TYPE_LABELS,
  type BookingStatus,
} from '../../types/booking'
import { formatVnd } from '../../types/catalog'
import { formatDateTimeVi } from '../../types/commerce'

const STATUS_TABS: Array<{ value: BookingStatus | ''; label: string }> = [
  { value: '', label: 'Tất cả' },
  { value: 'PENDING_DEPOSIT', label: BOOKING_STATUS_LABELS.PENDING_DEPOSIT },
  { value: 'CONFIRMED', label: BOOKING_STATUS_LABELS.CONFIRMED },
  { value: 'CHECKED_IN', label: BOOKING_STATUS_LABELS.CHECKED_IN },
  { value: 'IN_PROGRESS', label: BOOKING_STATUS_LABELS.IN_PROGRESS },
  { value: 'COMPLETED', label: BOOKING_STATUS_LABELS.COMPLETED },
  { value: 'CANCELLED', label: BOOKING_STATUS_LABELS.CANCELLED },
  { value: 'EXPIRED', label: BOOKING_STATUS_LABELS.EXPIRED },
  { value: 'NO_SHOW', label: BOOKING_STATUS_LABELS.NO_SHOW },
]

const PAGE_SIZE = 10

export function BookingsPage() {
  const [statusFilter, setStatusFilter] = useState<BookingStatus | ''>('')
  const [page, setPage] = useState(0)

  const bookingsQuery = useQuery({
    queryKey: ['bookings', { status: statusFilter, page, size: PAGE_SIZE }],
    queryFn: () =>
      bookingApi.listCustomerBookings({
        status: statusFilter,
        page,
        size: PAGE_SIZE,
      }),
  })

  const bookings = bookingsQuery.data?.items ?? []
  const meta = bookingsQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-[#12303A] sm:text-3xl">Lịch Spa của tôi</h1>
          <p className="mt-1 text-sm text-[#4A636C]">
            Theo dõi lịch hẹn chăm sóc Boss của Sen, thanh toán cọc 30% và đổi lịch trực tuyến.
          </p>
        </div>

        <Link
          to="/bookings/new"
          className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
        >
          <CalendarPlus className="h-4 w-4" />
          <span>Đặt lịch Spa mới</span>
        </Link>
      </div>

      {/* Status tabs */}
      <div className="flex flex-wrap gap-2">
        {STATUS_TABS.map((tab) => {
          const active = statusFilter === tab.value
          return (
            <button
              key={tab.label}
              type="button"
              onClick={() => {
                setStatusFilter(tab.value)
                setPage(0)
              }}
              className={`rounded-xl px-3.5 py-2 text-xs font-semibold transition-colors ${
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

      {bookingsQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách lịch Spa...
        </div>
      ) : bookingsQuery.isError ? (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{getBookingErrorMessage(bookingsQuery.error, 'Không thể tải danh sách lịch Spa.')}</span>
        </div>
      ) : bookings.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center space-y-4">
          <CalendarCheck2 className="mx-auto h-11 w-11 text-[var(--color-primary)] opacity-60" />
          <p className="text-sm font-semibold text-[#4A636C]">
            Bạn chưa có lịch hẹn Spa nào trong mục này.
          </p>
          <Link
            to="/bookings/new"
            className="btn-press inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
          >
            Đặt lịch Spa ngay
          </Link>
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map((bk) => (
            <article
              key={bk.id}
              className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs transition-colors hover:border-[var(--color-primary)]/40"
            >
              <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-sm font-bold text-[#12303A]">{bk.code}</span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        BOOKING_STATUS_BADGE_CLASSES[bk.status]
                      }`}
                    >
                      {BOOKING_STATUS_LABELS[bk.status]}
                    </span>
                  </div>
                  <p className="text-sm font-bold text-[#12303A]">
                    {bk.serviceName} ({SERVICE_TYPE_LABELS[bk.serviceType]}) · Bé {bk.petName}
                  </p>
                  <p className="text-xs text-[#4A636C]">
                    Thời gian: <strong>{formatBookingWindowVi(bk.startTime, bk.endTime)}</strong> ·
                    Groomer: <strong>{bk.groomerName}</strong>
                  </p>
                  {bk.status === 'PENDING_DEPOSIT' && bk.holdExpiresAt && (
                    <p className="text-xs font-semibold text-[#78350F]">
                      Giữ chỗ đến: {formatDateTimeVi(bk.holdExpiresAt)}
                    </p>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-4">
                  <div className="text-right text-xs">
                    <p className="text-base font-bold text-[var(--color-primary)]">
                      {formatVnd(bk.totalAmount)}
                    </p>
                    <p className="text-[#4A636C]">
                      Cọc 30%: {formatVnd(bk.depositAmount)} · Đã trả: {formatVnd(bk.paidAmount)}
                    </p>
                  </div>
                  <Link
                    to={`/bookings/${bk.code}`}
                    className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-4 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                  >
                    <span>Xem chi tiết</span>
                    <ChevronRight className="h-4 w-4" />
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
            Trang {page + 1} / {totalPages} ({meta?.total ?? 0} lịch hẹn)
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
