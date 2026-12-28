import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CalendarDays,
  CheckCircle2,
  CreditCard,
  Eye,
  ExternalLink,
  Radio,
  Search,
  UserCheck,
  X,
} from 'lucide-react'
import { AdminVietQrRefundBox } from '../../components/AdminVietQrRefundBox'
import { SpaProgressTimeline } from '../../components/SpaProgressTimeline'
import { useWebSocket, useWebSocketSubscription } from '../../contexts/WebSocketContext'
import { bookingApi } from '../../lib/bookingApi'
import { paymentApi } from '../../lib/paymentApi'
import { useAuthStore } from '../../stores/authStore'
import {
  BOOKING_PAYMENT_PROVIDER_LABELS,
  BOOKING_PAYMENT_TYPE_LABELS,
  BOOKING_STATUS_BADGE_CLASSES,
  BOOKING_STATUS_LABELS,
  formatBookingWindowVi,
  getBookingErrorMessage,
  SERVICE_TYPE_LABELS,
  type BookingStatus,
} from '../../types/booking'
import { formatVnd } from '../../types/catalog'
import { formatDateTimeVi, LATEST_PAYMENT_STATUS_LABELS } from '../../types/commerce'
import type { StaffScheduleEvent } from '../../types/notification'

const PAGE_SIZE = 20

const BALANCE_ELIGIBLE_STATUSES = new Set<BookingStatus>(['CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS'])
const ASSIGNABLE_STATUSES = new Set<BookingStatus>(['PENDING_DEPOSIT', 'CONFIRMED', 'CHECKED_IN'])

export function AdminBookingsPage() {
  const queryClient = useQueryClient()
  const { connected: wsConnected } = useWebSocket()
  const currentUser = useAuthStore((state) => state.user)
  const isAdmin = currentUser?.role === 'ADMIN'

  const [searchParams] = useSearchParams()
  const codeFromQuery = searchParams.get('code')

  const [searchText, setSearchText] = useState('')
  const [statusFilter, setStatusFilter] = useState<BookingStatus | ''>('')
  const [dateFilter, setDateFilter] = useState('')
  const [groomerFilter, setGroomerFilter] = useState<number | ''>('')
  const [page, setPage] = useState(0)
  const [selectedCode, setSelectedCode] = useState<string | null>(codeFromQuery)

  useEffect(() => {
    if (codeFromQuery) {
      setSelectedCode(codeFromQuery)
    }
  }, [codeFromQuery])
  const [assignGroomerId, setAssignGroomerId] = useState<number | ''>('')
  const [balancePayosUrl, setBalancePayosUrl] = useState<string | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const groomersQuery = useQuery({
    queryKey: ['admin', 'groomers'],
    queryFn: bookingApi.listGroomers,
    enabled: isAdmin,
  })

  const bookingsQuery = useQuery({
    queryKey: [
      'admin',
      'bookings',
      { q: searchText, status: statusFilter, date: dateFilter, groomerId: groomerFilter, page },
    ],
    queryFn: () =>
      bookingApi.listAdminBookings({
        q: searchText,
        status: statusFilter,
        date: dateFilter || undefined,
        groomerId: groomerFilter || undefined,
        page,
        size: PAGE_SIZE,
      }),
  })

  const detailQuery = useQuery({
    queryKey: ['admin', 'booking', selectedCode],
    queryFn: () => bookingApi.getAdminBooking(selectedCode!),
    enabled: Boolean(selectedCode),
  })

  useWebSocketSubscription<StaffScheduleEvent>('/topic/staff/schedule', () => {
    void queryClient.invalidateQueries({ queryKey: ['admin', 'bookings'] })
    void queryClient.invalidateQueries({ queryKey: ['admin-bookings'] })
    if (selectedCode) {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'booking', selectedCode] })
      void queryClient.invalidateQueries({ queryKey: ['admin-booking', selectedCode] })
    }
  })

  const detail = detailQuery.data ?? null

  useEffect(() => {
    if (detail) {
      setAssignGroomerId(detail.groomerId)
    }
  }, [detail])

  useEffect(() => {
    setBalancePayosUrl(null)
  }, [selectedCode])

  const statusMutation = useMutation({
    mutationFn: ({ code, status }: { code: string; status: 'CHECKED_IN' | 'NO_SHOW' }) =>
      bookingApi.updateAdminBookingStatus(code, status),
    onSuccess: (updated) => {
      queryClient.setQueryData(['admin', 'booking', updated.code], updated)
      queryClient.invalidateQueries({ queryKey: ['admin', 'bookings'] })
      setActionErr(null)
      setActionMsg(
        `Lịch hẹn ${updated.code} đã chuyển sang trạng thái "${BOOKING_STATUS_LABELS[updated.status]}".`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể cập nhật trạng thái lịch hẹn.'))
    },
  })

  const assignMutation = useMutation({
    mutationFn: ({ code, groomerId }: { code: string; groomerId: number }) =>
      bookingApi.assignGroomer(code, groomerId),
    onSuccess: (updated) => {
      queryClient.setQueryData(['admin', 'booking', updated.code], updated)
      queryClient.invalidateQueries({ queryKey: ['admin', 'bookings'] })
      setActionErr(null)
      setActionMsg(`Đã phân công Groomer ${updated.groomerName} cho lịch hẹn ${updated.code}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể phân công lại Groomer.'))
    },
  })

  const balanceMutation = useMutation({
    mutationFn: ({ code, provider }: { code: string; provider: 'CASH' | 'PAYOS' }) =>
      paymentApi.recordBookingBalancePayment(code, provider),
    onSuccess: (res, variables) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'booking', variables.code] })
      queryClient.invalidateQueries({ queryKey: ['admin', 'bookings'] })
      setActionErr(null)
      if (variables.provider === 'PAYOS' && res.paymentUrl) {
        setBalancePayosUrl(res.paymentUrl)
        setActionMsg(
          `Đã tạo liên kết thanh toán PayOS cho 70% còn lại (${formatVnd(res.payment.amount)}).`,
        )
      } else {
        setBalancePayosUrl(null)
        setActionMsg(
          `Đã thu đủ 70% tiền mặt (${formatVnd(res.payment.amount)}) cho lịch hẹn ${variables.code}.`,
        )
      }
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể ghi nhận thanh toán 70% còn lại.'))
    },
  })

  const refundMutation = useMutation({
    mutationFn: (paymentId: number) => paymentApi.confirmManualRefund(paymentId),
    onSuccess: (payment) => {
      const targetCode = payment.bookingCode ?? selectedCode
      if (targetCode) {
        queryClient.invalidateQueries({ queryKey: ['admin', 'booking', targetCode] })
      }
      queryClient.invalidateQueries({ queryKey: ['admin', 'bookings'] })
      setActionErr(null)
      setActionMsg(`Đã xác nhận hoàn tiền thủ công cho giao dịch ${payment.txnRef}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể xác nhận hoàn tiền thủ công.'))
    },
  })

  const bookings = bookingsQuery.data?.items ?? []
  const meta = bookingsQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1
  const groomers = groomersQuery.data ?? []

  const refundPendingPayment =
    detail?.payments.find((p) => p.status === 'REFUND_PENDING') ?? null
  const canCollectBalance =
    detail !== null &&
    detail.remainingAmount > 0 &&
    BALANCE_ELIGIBLE_STATUSES.has(detail.status)

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <CalendarDays className="h-5 w-5" />
          </span>
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold text-[#12303A]">Quản lý lịch đặt Spa</h1>
              {wsConnected && (
                <span className="inline-flex items-center gap-1.5 rounded-full bg-[#DDF1EE] px-2.5 py-0.5 text-[11px] font-bold text-[#0B6B6A]">
                  <Radio className="h-3 w-3 animate-pulse" />
                  <span>Lịch trực tiếp</span>
                </span>
              )}
            </div>
            <p className="text-sm text-[#4A636C]">
              Check-in khách hàng, thu nốt 70% tại quầy và điều phối lịch hẹn ({currentUser?.role})
            </p>
          </div>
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

      {/* Filters */}
      <section className="flex flex-wrap items-center gap-3 rounded-2xl border border-[#12303A]/10 bg-white p-4">
        <div className="relative min-w-[220px] flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
          <input
            type="search"
            aria-label="Tìm kiếm lịch hẹn"
            value={searchText}
            onChange={(e) => {
              setSearchText(e.target.value)
              setPage(0)
            }}
            placeholder="Tìm theo mã lịch, tên khách hàng hoặc thú cưng..."
            className="h-10 w-full rounded-xl border border-[#12303A]/15 pr-3 pl-9 text-sm"
          />
        </div>

        <select
          aria-label="Lọc trạng thái lịch hẹn"
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value as BookingStatus | '')
            setPage(0)
          }}
          className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
        >
          <option value="">Tất cả trạng thái</option>
          {(Object.keys(BOOKING_STATUS_LABELS) as BookingStatus[]).map((st) => (
            <option key={st} value={st}>
              {BOOKING_STATUS_LABELS[st]}
            </option>
          ))}
        </select>

        <input
          type="date"
          aria-label="Lọc theo ngày hẹn"
          value={dateFilter}
          onChange={(e) => {
            setDateFilter(e.target.value)
            setPage(0)
          }}
          className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
        />

        {isAdmin && (
          <select
            aria-label="Lọc theo Groomer"
            value={groomerFilter}
            onChange={(e) => {
              setGroomerFilter(e.target.value ? Number(e.target.value) : '')
              setPage(0)
            }}
            className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
          >
            <option value="">Tất cả Groomer</option>
            {groomers.map((g) => (
              <option key={g.id} value={g.id}>
                {g.fullName}
              </option>
            ))}
          </select>
        )}
      </section>

      {bookings.some((bk) => bk.refundPending) && (
        <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[#FCA5A5]/60 bg-[#FEF2F2] px-4 py-2.5 text-xs text-[#991B1B]">
          <span className="font-semibold">
            Các lịch hẹn tô nền đỏ nhạt là giao dịch cần hoàn tiền cọc cho khách hàng.
          </span>
          <span className="rounded-full bg-[#FEE2E2] px-2.5 py-0.5 font-bold text-[#B91C1C]">
            {bookings.filter((bk) => bk.refundPending).length} lịch hẹn cần hoàn tiền cọc
          </span>
        </div>
      )}

      {/* Bookings List */}
      {bookingsQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách lịch đặt Spa...
        </div>
      ) : bookingsQuery.isError ? (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          {getBookingErrorMessage(bookingsQuery.error, 'Không thể tải danh sách lịch đặt Spa.')}
        </div>
      ) : bookings.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center text-sm font-semibold text-[#4A636C]">
          Không có lịch hẹn nào phù hợp.
        </div>
      ) : (
        <div className="space-y-3">
          {bookings.map((bk) => {
            const selected = selectedCode === bk.code
            const needsRefund = Boolean(bk.refundPending)
            return (
              <article
                key={bk.id}
                data-needs-refund={needsRefund ? 'true' : 'false'}
                className={`rounded-3xl border p-5 shadow-xs transition-colors ${
                  needsRefund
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
                      <span className="font-mono text-sm font-bold text-[#12303A]">{bk.code}</span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          BOOKING_STATUS_BADGE_CLASSES[bk.status]
                        }`}
                      >
                        {BOOKING_STATUS_LABELS[bk.status]}
                      </span>
                      {needsRefund && (
                        <span className="rounded-full bg-[#FEE2E2] px-2.5 py-0.5 text-[11px] font-bold text-[#B91C1C]">
                          Cần hoàn tiền cọc
                        </span>
                      )}
                      {BALANCE_ELIGIBLE_STATUSES.has(bk.status) && bk.totalAmount > bk.paidAmount && (
                        <span className="rounded-full bg-[#FFF7E0] px-2.5 py-0.5 text-[11px] font-bold text-[#78350F]">
                          Chờ thu tại quầy: {formatVnd(bk.totalAmount - bk.paidAmount)}
                        </span>
                      )}
                    </div>
                    <p className="text-xs text-[#4A636C]">
                      <strong>{bk.serviceName}</strong> ({SERVICE_TYPE_LABELS[bk.serviceType]}) · Bé{' '}
                      <strong>{bk.petName}</strong> · Groomer: <strong>{bk.groomerName}</strong> ·{' '}
                      {formatBookingWindowVi(bk.startTime, bk.endTime)}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-3">
                    <div className="text-right text-xs">
                      <p className="font-bold text-[var(--color-primary)]">
                        {formatVnd(bk.totalAmount)}
                      </p>
                      <p className="text-[#4A636C]">Đã thu: {formatVnd(bk.paidAmount)}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() =>
                        setSelectedCode((prev) => (prev === bk.code ? null : bk.code))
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

      {/* Detail Panel */}
      {selectedCode && (
        <section className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-6 space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-mono text-lg font-bold text-[#12303A]">
              Chi tiết lịch hẹn #{selectedCode}
            </h2>
            <button
              type="button"
              onClick={() => setSelectedCode(null)}
              className="rounded-xl border border-[#12303A]/15 bg-white px-3 py-1.5 text-xs font-semibold text-[#12303A]"
            >
              Đóng chi tiết
            </button>
          </div>

          {detailQuery.isLoading ? (
            <p className="text-sm text-[#4A636C]">Đang tải chi tiết lịch hẹn...</p>
          ) : detailQuery.isError || !detail ? (
            <div role="alert" className="rounded-xl bg-[#FFF0EB] p-3 text-xs text-[#9A3412]">
              {getBookingErrorMessage(detailQuery.error, 'Không thể tải chi tiết lịch hẹn.')}
            </div>
          ) : (
            <div className="space-y-5">
              <div className="grid gap-4 md:grid-cols-2">
                <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-1.5 text-xs">
                  <div className="flex items-center gap-1.5 font-bold text-[#12303A]">
                    <UserCheck className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Khách hàng &amp; Lịch hẹn</span>
                  </div>
                  <p className="font-bold text-[#12303A]">{detail.customerName}</p>
                  <p className="text-[#4A636C]">
                    Dịch vụ: <strong>{detail.serviceName}</strong> · Bé{' '}
                    <strong>{detail.petName}</strong>
                  </p>
                  <p className="text-[#4A636C]">
                    Groomer: <strong className="text-[#12303A]">{detail.groomerName}</strong>
                  </p>
                  <p className="text-[#4A636C]">
                    Thời gian: {formatBookingWindowVi(detail.startTime, detail.endTime)}
                  </p>
                  {detail.note && <p className="text-[#4A636C]">Ghi chú: {detail.note}</p>}
                </div>

                <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-1.5 text-xs">
                  <div className="flex items-center gap-1.5 font-bold text-[#12303A]">
                    <CreditCard className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Thanh toán (Cọc 30% + Còn lại 70%)</span>
                  </div>
                  <div className="space-y-1 pt-1">
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Tổng chi phí</span>
                      <span className="font-bold text-[#12303A]">
                        {formatVnd(detail.totalAmount)}
                      </span>
                    </div>
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Đã thanh toán</span>
                      <span className="font-bold text-[#047857]">
                        {formatVnd(detail.paidAmount)}
                      </span>
                    </div>
                    <div className="flex justify-between border-t border-[#12303A]/10 pt-1 text-sm font-bold text-[#12303A]">
                      <span>Còn lại tại quầy</span>
                      <span className="text-[var(--color-primary)]">
                        {formatVnd(detail.remainingAmount)}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Spa Progress Timeline */}
              <SpaProgressTimeline
                steps={detail.progressSteps ?? []}
                bookingStatus={detail.status}
                realtimeConnected={wsConnected}
              />

              {/* Payments ledger */}
              <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-2">
                <h3 className="text-xs font-bold text-[#12303A] uppercase">Giao dịch thanh toán</h3>
                {detail.payments.length === 0 ? (
                  <p className="text-xs text-[#4A636C]">Chưa có giao dịch nào.</p>
                ) : (
                  <div className="divide-y divide-[#12303A]/10 text-xs">
                    {detail.payments.map((p) => (
                      <div key={p.id} className="flex items-center justify-between gap-2 py-2">
                        <div>
                          <span className="font-bold text-[#12303A]">
                            {BOOKING_PAYMENT_TYPE_LABELS[p.paymentType]}
                          </span>{' '}
                          · {BOOKING_PAYMENT_PROVIDER_LABELS[p.provider]} ·{' '}
                          <span className="font-mono text-[#4A636C]">{p.txnRef}</span>
                          <div className="text-[#4A636C]">
                            {LATEST_PAYMENT_STATUS_LABELS[p.status]} ·{' '}
                            {formatDateTimeVi(p.paidAt ?? p.createdAt)}
                          </div>
                        </div>
                        <span className="font-bold text-[#12303A]">{formatVnd(p.amount)}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {detail.payments
                .filter((p) => p.status === 'REFUND_PENDING' || p.status === 'REFUNDED')
                .map((payment) => (
                  <AdminVietQrRefundBox
                    key={`vietqr-refund-${payment.id}`}
                    paymentStatus={payment.status}
                    refundBankInfo={payment.refundBankInfo}
                    refundedAt={payment.refundedAt}
                    amount={payment.amount}
                    referenceCode={detail.code}
                  />
                ))}

              {balancePayosUrl && (
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[var(--color-primary)]/30 bg-white p-4 text-xs">
                  <span className="font-semibold text-[#12303A]">
                    Liên kết PayOS thu nốt 70% đã sẵn sàng:
                  </span>
                  <a
                    href={balancePayosUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="btn-press inline-flex h-9 items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-4 font-semibold text-white"
                  >
                    <span>Mở cổng PayOS</span>
                    <ExternalLink className="h-3.5 w-3.5" />
                  </a>
                </div>
              )}

              {/* Desk Actions */}
              <div className="flex flex-wrap items-center gap-2.5">
                {detail.status === 'CONFIRMED' && (
                  <>
                    <button
                      type="button"
                      disabled={statusMutation.isPending}
                      onClick={() =>
                        statusMutation.mutate({ code: detail.code, status: 'CHECKED_IN' })
                      }
                      className="btn-press inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-50"
                    >
                      Check-in
                    </button>
                    <button
                      type="button"
                      disabled={statusMutation.isPending}
                      onClick={() =>
                        statusMutation.mutate({ code: detail.code, status: 'NO_SHOW' })
                      }
                      className="inline-flex h-10 items-center rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] disabled:opacity-50"
                    >
                      No-show
                    </button>
                  </>
                )}

                {canCollectBalance && (
                  <>
                    <button
                      type="button"
                      disabled={balanceMutation.isPending}
                      onClick={() =>
                        balanceMutation.mutate({ code: detail.code, provider: 'CASH' })
                      }
                      className="btn-press inline-flex h-10 items-center rounded-xl bg-[#047857] px-4 text-xs font-semibold text-white disabled:opacity-50"
                    >
                      Thu nốt 70% tại quầy (Tiền mặt)
                    </button>
                    <button
                      type="button"
                      disabled={balanceMutation.isPending}
                      onClick={() =>
                        balanceMutation.mutate({ code: detail.code, provider: 'PAYOS' })
                      }
                      className="inline-flex h-10 items-center rounded-xl border border-[var(--color-primary)] bg-white px-4 text-xs font-semibold text-[var(--color-primary)] hover:bg-[var(--color-surface)] disabled:opacity-50"
                    >
                      Thu nốt 70% (PayOS)
                    </button>
                  </>
                )}

                {isAdmin && ASSIGNABLE_STATUSES.has(detail.status) && (
                  <div className="flex flex-wrap items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white p-1.5">
                    <select
                      aria-label="Phân công Groomer"
                      value={assignGroomerId}
                      onChange={(e) => setAssignGroomerId(Number(e.target.value))}
                      className="h-8 rounded-lg border border-[#12303A]/15 px-2.5 text-xs"
                    >
                      {groomers.map((g) => (
                        <option key={g.id} value={g.id}>
                          {g.fullName}
                        </option>
                      ))}
                    </select>
                    <button
                      type="button"
                      disabled={!assignGroomerId || assignMutation.isPending}
                      onClick={() =>
                        assignMutation.mutate({
                          code: detail.code,
                          groomerId: Number(assignGroomerId),
                        })
                      }
                      className="btn-press inline-flex h-8 items-center rounded-lg bg-[#12303A] px-3 text-xs font-semibold text-white disabled:opacity-50"
                    >
                      Đổi Groomer
                    </button>
                  </div>
                )}

                {isAdmin && refundPendingPayment && (
                  <button
                    type="button"
                    disabled={refundMutation.isPending}
                    onClick={() => refundMutation.mutate(refundPendingPayment.id)}
                    className="btn-press inline-flex h-10 items-center rounded-xl bg-[#12303A] px-4 text-xs font-semibold text-white disabled:opacity-50"
                  >
                    {refundMutation.isPending ? 'Đang xác nhận...' : 'Xác nhận đã hoàn tiền'}
                  </button>
                )}
              </div>
            </div>
          )}
        </section>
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
