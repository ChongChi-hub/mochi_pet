import { useMemo, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CalendarClock,
  CheckCircle2,
  CreditCard,
  Info,
  PawPrint,
  RefreshCw,
  XCircle,
} from 'lucide-react'
import { browserNavigation } from '../lib/api'
import { bookingApi } from '../lib/bookingApi'
import { paymentApi } from '../lib/paymentApi'
import { SpaProgressTimeline } from '../components/SpaProgressTimeline'
import { useWebSocket, useWebSocketSubscription } from '../contexts/WebSocketContext'
import {
  BOOKING_PAYMENT_PROVIDER_LABELS,
  BOOKING_PAYMENT_TYPE_LABELS,
  BOOKING_STATUS_BADGE_CLASSES,
  BOOKING_STATUS_LABELS,
  formatBookingWindowVi,
  getBookingErrorMessage,
  getTodayDateStr,
  mergeBookingProgress,
  SERVICE_TYPE_LABELS,
  type BookingDetail,
  type BookingProgress,
} from '../types/booking'
import { formatVnd } from '../types/catalog'
import { formatDateTimeVi, LATEST_PAYMENT_STATUS_LABELS } from '../types/commerce'
import type { NotificationItem } from '../types/notification'

export function BookingDetailPage() {
  const { code = '' } = useParams()
  const queryClient = useQueryClient()
  const { connected: wsConnected } = useWebSocket()

  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [showReschedule, setShowReschedule] = useState(false)
  const [newDate, setNewDate] = useState(() => getTodayDateStr())
  const [selectedSlotStart, setSelectedSlotStart] = useState('')
  const [chosenGroomerId, setChosenGroomerId] = useState<number | ''>('')

  const bookingQuery = useQuery({
    queryKey: ['booking', code],
    queryFn: () => bookingApi.getCustomerBooking(code),
    enabled: Boolean(code),
  })

  const booking = bookingQuery.data ?? null
  const activeCode = booking?.code || code

  useWebSocketSubscription<BookingProgress>(
    activeCode ? `/user/queue/bookings/${activeCode}` : null,
    (incoming) => {
      if (!incoming || typeof incoming.id !== 'number') {
        return
      }
      queryClient.setQueryData<BookingDetail>(['booking', code], (prev) => {
        if (!prev) {
          return prev
        }
        return {
          ...prev,
          progressSteps: mergeBookingProgress(prev.progressSteps, incoming),
        }
      })
      void queryClient.invalidateQueries({ queryKey: ['booking', code] })
    },
    Boolean(activeCode),
  )

  useWebSocketSubscription<NotificationItem>(
    '/user/queue/notifications',
    (notification) => {
      if (notification?.link === `/bookings/${activeCode}`) {
        void queryClient.invalidateQueries({ queryKey: ['booking', code] })
      }
    },
    Boolean(activeCode),
  )

  const availabilityQuery = useQuery({
    queryKey: [
      'bookings',
      'reschedule-availability',
      { serviceId: booking?.serviceId, date: newDate, petId: booking?.petId },
    ],
    queryFn: () =>
      bookingApi.getAvailability({
        serviceId: booking!.serviceId,
        date: newDate,
        petId: booking!.petId,
      }),
    enabled: Boolean(showReschedule && booking && newDate),
  })

  const slots = availabilityQuery.data?.slots ?? []
  const selectedSlot = useMemo(
    () => slots.find((s) => s.startTime === selectedSlotStart) ?? null,
    [slots, selectedSlotStart],
  )

  const payDepositMutation = useMutation({
    mutationFn: (bookingCode: string) => paymentApi.createPayosPayment({ bookingCode }),
    onSuccess: (res) => {
      browserNavigation.assign(res.checkoutUrl)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể khởi tạo thanh toán PayOS cho tiền cọc.'))
      queryClient.invalidateQueries({ queryKey: ['booking', code] })
    },
  })

  const cancelMutation = useMutation({
    mutationFn: () => bookingApi.cancelCustomerBooking(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['booking', code], updated)
      queryClient.invalidateQueries({ queryKey: ['bookings'] })
      setActionErr(null)
      setShowReschedule(false)
      setActionMsg('Lịch hẹn Spa đã được hủy.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể hủy lịch hẹn.'))
    },
  })

  const rescheduleMutation = useMutation({
    mutationFn: () => {
      if (!selectedSlot) {
        throw new Error('Vui lòng chọn khung giờ mới.')
      }
      return bookingApi.rescheduleCustomerBooking(code, {
        startTime: selectedSlot.startTime,
        groomerId: chosenGroomerId !== '' ? Number(chosenGroomerId) : undefined,
      })
    },
    onSuccess: (updated) => {
      queryClient.setQueryData(['booking', code], updated)
      queryClient.invalidateQueries({ queryKey: ['bookings'] })
      setActionErr(null)
      setShowReschedule(false)
      setSelectedSlotStart('')
      setChosenGroomerId('')
      setActionMsg('Đã đổi lịch hẹn Spa thành công.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể đổi lịch hẹn.'))
      setSelectedSlotStart('')
      availabilityQuery.refetch()
    },
  })

  if (bookingQuery.isLoading) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải chi tiết lịch hẹn Spa...
        </div>
      </div>
    )
  }

  if (bookingQuery.isError || !booking) {
    return (
      <div className="mx-auto max-w-4xl space-y-4 px-4 py-12 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{getBookingErrorMessage(bookingQuery.error, 'Không tìm thấy lịch hẹn Spa.')}</span>
        </div>
        <Link
          to="/bookings"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[var(--color-primary)] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại danh sách lịch Spa
        </Link>
      </div>
    )
  }

  const canPayDeposit = booking.status === 'PENDING_DEPOSIT'

  const handleRescheduleSubmit = (e: FormEvent) => {
    e.preventDefault()
    setActionErr(null)
    rescheduleMutation.mutate()
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <Link
        to="/bookings"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#4A636C] hover:text-[var(--color-primary)]"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại danh sách lịch Spa
      </Link>

      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-4 rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs">
        <div className="space-y-2">
          <div className="flex flex-wrap items-center gap-2.5">
            <h1 className="font-mono text-xl font-bold text-[#12303A] sm:text-2xl">
              Lịch hẹn #{booking.code}
            </h1>
            <span
              className={`rounded-full px-3 py-1 text-xs font-bold ${
                BOOKING_STATUS_BADGE_CLASSES[booking.status]
              }`}
            >
              {BOOKING_STATUS_LABELS[booking.status]}
            </span>
          </div>
          <p className="text-xs text-[#4A636C]">
            Thời gian hẹn:{' '}
            <strong className="text-[#12303A]">
              {formatBookingWindowVi(booking.startTime, booking.endTime)}
            </strong>
          </p>
          {booking.status === 'PENDING_DEPOSIT' && booking.holdExpiresAt && (
            <p className="text-xs font-semibold text-[#9A6B00]">
              Giữ chỗ đến: {formatDateTimeVi(booking.holdExpiresAt)}
            </p>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {canPayDeposit && (
            <button
              type="button"
              disabled={payDepositMutation.isPending}
              onClick={() => payDepositMutation.mutate(booking.code)}
              className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-60"
            >
              <RefreshCw className="h-4 w-4" />
              <span>
                {payDepositMutation.isPending
                  ? 'Đang chuyển hướng...'
                  : 'Thanh toán cọc PayOS (30%)'}
              </span>
            </button>
          )}

          {booking.canReschedule && (
            <button
              type="button"
              onClick={() => setShowReschedule((prev) => !prev)}
              className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
            >
              <CalendarClock className="h-4 w-4 text-[var(--color-primary)]" />
              <span>Đổi lịch</span>
            </button>
          )}

          {booking.canCancel && (
            <button
              type="button"
              disabled={cancelMutation.isPending}
              onClick={() => cancelMutation.mutate()}
              className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] hover:bg-[#FFE3DA] disabled:opacity-60"
            >
              <XCircle className="h-4 w-4" />
              <span>{cancelMutation.isPending ? 'Đang hủy...' : 'Hủy lịch'}</span>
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

      {/* Reschedule Inline Form */}
      {showReschedule && booking.canReschedule && (
        <form
          onSubmit={handleRescheduleSubmit}
          className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-6 space-y-4"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-base font-bold text-[#12303A]">Chọn ngày &amp; khung giờ mới</h2>
            <button
              type="button"
              onClick={() => setShowReschedule(false)}
              className="rounded-lg border border-[#12303A]/15 bg-white px-3 py-1 text-xs font-semibold text-[#12303A]"
            >
              Đóng
            </button>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label
                htmlFor="reschedule-date"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Ngày hẹn mới
              </label>
              <input
                id="reschedule-date"
                type="date"
                value={newDate}
                min={getTodayDateStr()}
                onChange={(e) => {
                  setNewDate(e.target.value)
                  setSelectedSlotStart('')
                  setChosenGroomerId('')
                }}
                className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
              />
            </div>

            {selectedSlot && selectedSlot.availableGroomers.length > 0 && (
              <div>
                <label
                  htmlFor="reschedule-groomer"
                  className="mb-1.5 block text-xs font-bold text-[#12303A]"
                >
                  Groomer (tùy chọn)
                </label>
                <select
                  id="reschedule-groomer"
                  value={chosenGroomerId}
                  onChange={(e) =>
                    setChosenGroomerId(e.target.value ? Number(e.target.value) : '')
                  }
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                >
                  <option value="">Giữ Groomer hiện tại hoặc tự động</option>
                  {selectedSlot.availableGroomers.map((g) => (
                    <option key={g.id} value={g.id}>
                      {g.fullName}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          {availabilityQuery.isLoading ? (
            <p className="text-xs text-[#4A636C]">Đang tải khung giờ trống...</p>
          ) : slots.length === 0 ? (
            <p className="text-xs text-[#4A636C]">
              Không có khung giờ trống cho ngày đã chọn.
            </p>
          ) : (
            <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
              {slots.map((slot) => {
                const active = selectedSlotStart === slot.startTime
                return (
                  <button
                    key={slot.startTime}
                    type="button"
                    onClick={() => {
                      setSelectedSlotStart(slot.startTime)
                      setChosenGroomerId('')
                    }}
                    className={`rounded-xl border px-3 py-2 text-left text-xs ${
                      active
                        ? 'border-[var(--color-primary)] bg-white font-bold text-[var(--color-primary)] ring-1 ring-[var(--color-primary)]'
                        : 'border-[#12303A]/15 bg-white text-[#12303A]'
                    }`}
                  >
                    <div>{slot.label}</div>
                    <div className="text-[11px] font-normal text-[#4A636C]">
                      {slot.availableGroomers.length} Groomer
                    </div>
                  </button>
                )
              })}
            </div>
          )}

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={!selectedSlot || rescheduleMutation.isPending}
              className="btn-press inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white disabled:opacity-50"
            >
              {rescheduleMutation.isPending ? 'Đang đổi lịch...' : 'Xác nhận đổi lịch'}
            </button>
          </div>
        </form>
      )}

      {/* Refund policy note */}
      {booking.canCancel && (
        <div
          role="note"
          className="flex items-start gap-2.5 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface-alt)] p-4 text-xs leading-relaxed text-[#12303A]"
        >
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
          <span>
            <strong>Chính sách hủy lịch &amp; hoàn cọc 24 giờ:</strong> Hủy lịch trước giờ hẹn ít
            nhất <strong>24 giờ</strong> sẽ được hoàn lại tiền cọc 30% (chờ Quản trị viên xác nhận
            hoàn tiền thủ công). Hủy trong vòng 24 giờ trước giờ hẹn sẽ không được hoàn tiền cọc.
          </span>
        </div>
      )}

      {/* Service & Payment Breakdown */}
      <div className="grid gap-6 md:grid-cols-2">
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-2.5">
          <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
            <PawPrint className="h-4 w-4 text-[var(--color-primary)]" />
            <h2>Thông tin dịch vụ &amp; Thú cưng</h2>
          </div>
          <p className="text-sm font-bold text-[#12303A]">
            {booking.serviceName} ({SERVICE_TYPE_LABELS[booking.serviceType]})
          </p>
          <p className="text-sm text-[#4A636C]">
            Thú cưng: <strong className="text-[#12303A]">{booking.petName}</strong>
          </p>
          <p className="text-sm text-[#4A636C]">
            Groomer phụ trách: <strong className="text-[#12303A]">{booking.groomerName}</strong>
          </p>
          {booking.note && (
            <p className="rounded-xl bg-[#FAFCFC] p-3 text-xs text-[#4A636C]">
              <strong className="text-[#12303A]">Ghi chú: </strong>
              {booking.note}
            </p>
          )}
        </section>

        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-2.5">
          <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
            <CreditCard className="h-4 w-4 text-[var(--color-primary)]" />
            <h2>Tổng quan thanh toán</h2>
          </div>
          <div className="space-y-1.5 text-sm">
            <div className="flex justify-between text-[#4A636C]">
              <span>Tổng giá dịch vụ</span>
              <span className="font-bold text-[#12303A]">{formatVnd(booking.totalAmount)}</span>
            </div>
            <div className="flex justify-between text-[#4A636C]">
              <span>Tiền cọc (30%)</span>
              <span className="font-semibold text-[#12303A]">
                {formatVnd(booking.depositAmount)}
              </span>
            </div>
            <div className="flex justify-between text-[#4A636C]">
              <span>Đã thanh toán</span>
              <span className="font-bold text-[#047857]">{formatVnd(booking.paidAmount)}</span>
            </div>
            <div className="flex justify-between border-t border-[#12303A]/10 pt-2 text-sm font-bold text-[#12303A]">
              <span>Còn lại (70% tại quầy)</span>
              <span className="text-[var(--color-primary)]">
                {formatVnd(booking.remainingAmount)}
              </span>
            </div>
          </div>
        </section>
      </div>

      {/* Realtime Spa Progress Timeline */}
      <SpaProgressTimeline
        steps={booking.progressSteps ?? []}
        bookingStatus={booking.status}
        realtimeConnected={wsConnected}
      />

      {/* Payment Ledger */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-3">
        <h2 className="text-base font-bold text-[#12303A]">Lịch sử giao dịch thanh toán</h2>
        {booking.payments.length === 0 ? (
          <p className="text-xs text-[#4A636C]">Chưa có giao dịch nào được ghi nhận.</p>
        ) : (
          <div className="divide-y divide-[#12303A]/10 text-xs">
            {booking.payments.map((p) => (
              <div key={p.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                <div className="space-y-0.5">
                  <p className="font-bold text-[#12303A]">
                    {BOOKING_PAYMENT_TYPE_LABELS[p.paymentType]} ·{' '}
                    {BOOKING_PAYMENT_PROVIDER_LABELS[p.provider]}
                  </p>
                  <p className="text-[#4A636C]">
                    Mã GD: <span className="font-mono">{p.txnRef}</span> ·{' '}
                    {p.paidAt
                      ? `Thanh toán lúc ${formatDateTimeVi(p.paidAt)}`
                      : `Tạo lúc ${formatDateTimeVi(p.createdAt)}`}
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-sm font-bold text-[#12303A]">{formatVnd(p.amount)}</p>
                  <p className="font-semibold text-[#4A636C]">
                    {LATEST_PAYMENT_STATUS_LABELS[p.status]}
                  </p>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
