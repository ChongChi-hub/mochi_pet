import { useEffect, useMemo, useState, type ChangeEvent, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CalendarCheck,
  CheckCircle2,
  ClipboardList,
  ExternalLink,
  ImagePlus,
  PawPrint,
  Play,
  Radio,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react'
import { SpaProgressTimeline } from '../components/SpaProgressTimeline'
import { useWebSocket, useWebSocketSubscription } from '../contexts/WebSocketContext'
import { getApiErrorMessage } from '../lib/api'
import { bookingApi } from '../lib/bookingApi'
import { paymentApi } from '../lib/paymentApi'
import { petApi } from '../lib/petApi'
import { uploadApi } from '../lib/uploadApi'
import { useAuthStore } from '../stores/authStore'
import {
  BOOKING_STATUS_BADGE_CLASSES,
  BOOKING_STATUS_LABELS,
  formatBookingWindowVi,
  getBookingErrorMessage,
  mergeBookingProgress,
  mergeBookingProgressList,
  PROGRESS_STEP_LABELS,
  SERVICE_TYPE_LABELS,
  type BookingProgress,
  type BookingProgressStep,
  type BookingStatus,
  type BookingSummary,
} from '../types/booking'
import { formatVnd } from '../types/catalog'
import type { StaffScheduleEvent } from '../types/notification'
import { ALLERGEN_LABELS, COAT_LABELS, SPECIES_LABELS } from '../types/pet'

const PAGE_SIZE = 20
const BALANCE_ELIGIBLE_STATUSES = new Set<BookingStatus>(['CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS'])
const IN_PROGRESS_STEP_OPTIONS: readonly BookingProgressStep[] = [
  'BATHING',
  'DRYING',
  'TRIMMING',
  'DONE',
] as const
const CHECKED_IN_STEP_OPTIONS: readonly BookingProgressStep[] = ['CHECKED_IN'] as const

export function StaffBookingsPage() {
  const queryClient = useQueryClient()
  const { connected: wsConnected } = useWebSocket()
  const currentUser = useAuthStore((state) => state.user)
  const isAdmin = currentUser?.role === 'ADMIN'

  const [statusFilter, setStatusFilter] = useState<BookingStatus | ''>('')
  const [dateFilter, setDateFilter] = useState('')
  const [groomerFilter, setGroomerFilter] = useState<number | ''>('')
  const [page, setPage] = useState(0)
  const [selectedPetId, setSelectedPetId] = useState<number | null>(null)
  const [selectedCode, setSelectedCode] = useState<string | null>(null)
  const [progressByCode, setProgressByCode] = useState<Record<string, BookingProgress[]>>({})
  const [progressStep, setProgressStep] = useState<BookingProgressStep>('BATHING')
  const [progressNote, setProgressNote] = useState('')
  const [progressMediaUrl, setProgressMediaUrl] = useState('')
  const [photoUploading, setPhotoUploading] = useState(false)
  const [photoUploadErr, setPhotoUploadErr] = useState<string | null>(null)
  const [balanceVnpayInfo, setBalanceVnpayInfo] = useState<{
    code: string
    url: string
  } | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  useWebSocketSubscription<StaffScheduleEvent>('/topic/staff/schedule', () => {
    void queryClient.invalidateQueries({ queryKey: ['staff', 'bookings'] })
    void queryClient.invalidateQueries({ queryKey: ['staff-bookings'] })
    if (selectedCode) {
      void queryClient.invalidateQueries({ queryKey: ['staff-booking', selectedCode] })
    }
  })

  const groomersQuery = useQuery({
    queryKey: ['admin', 'groomers'],
    queryFn: bookingApi.listGroomers,
    enabled: isAdmin,
  })

  const todayQuery = useQuery({
    queryKey: ['staff', 'bookings', 'today', groomerFilter || undefined],
    queryFn: () =>
      bookingApi.listStaffTodayBookings(groomerFilter ? Number(groomerFilter) : undefined),
  })

  const listQuery = useQuery({
    queryKey: [
      'staff',
      'bookings',
      { status: statusFilter, date: dateFilter, groomerId: groomerFilter, page },
    ],
    queryFn: () =>
      bookingApi.listStaffBookings({
        status: statusFilter,
        date: dateFilter || undefined,
        groomerId: groomerFilter || undefined,
        page,
        size: PAGE_SIZE,
      }),
  })

  const petQuery = useQuery({
    queryKey: ['staff', 'pet', selectedPetId],
    queryFn: () => petApi.getPet(selectedPetId!),
    enabled: Boolean(selectedPetId),
  })

  const staffProgressQuery = useQuery({
    queryKey: ['staff-booking', selectedCode, 'progress'],
    queryFn: () => bookingApi.getStaffBookingProgress(selectedCode!),
    enabled: Boolean(selectedCode),
  })

  const startMutation = useMutation({
    mutationFn: (code: string) => bookingApi.startStaffBooking(code),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['staff', 'bookings'] })
      queryClient.invalidateQueries({ queryKey: ['staff-bookings'] })
      if (updated.progressSteps) {
        setProgressByCode((prev) => ({
          ...prev,
          [updated.code]: mergeBookingProgressList(prev[updated.code], updated.progressSteps),
        }))
      }
      setSelectedCode(updated.code)
      setActionErr(null)
      setActionMsg(`Đã bắt đầu thực hiện dịch vụ cho lịch hẹn ${updated.code}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể bắt đầu lịch hẹn.'))
    },
  })

  const completeMutation = useMutation({
    mutationFn: (code: string) => bookingApi.completeStaffBooking(code),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['staff', 'bookings'] })
      queryClient.invalidateQueries({ queryKey: ['staff-bookings'] })
      if (updated.progressSteps) {
        setProgressByCode((prev) => ({
          ...prev,
          [updated.code]: mergeBookingProgressList(prev[updated.code], updated.progressSteps),
        }))
      }
      setActionErr(null)
      setActionMsg(`Đã hoàn thành dịch vụ cho lịch hẹn ${updated.code}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể hoàn thành dịch vụ.'))
    },
  })

  const addProgressMutation = useMutation({
    mutationFn: ({
      code,
      step,
      note,
      mediaUrl,
    }: {
      code: string
      step: BookingProgressStep
      note: string
      mediaUrl: string
    }) =>
      bookingApi.addStaffBookingProgress(code, {
        step,
        note: note.trim() || undefined,
        mediaUrl: mediaUrl.trim() || undefined,
      }),
    onSuccess: (created) => {
      setProgressByCode((prev) => ({
        ...prev,
        [created.bookingCode]: mergeBookingProgress(prev[created.bookingCode], created),
      }))
      setProgressNote('')
      setProgressMediaUrl('')
      setPhotoUploadErr(null)
      queryClient.invalidateQueries({ queryKey: ['staff', 'bookings'] })
      queryClient.invalidateQueries({ queryKey: ['staff-bookings'] })
      queryClient.invalidateQueries({ queryKey: ['staff-booking', created.bookingCode] })
      setActionErr(null)
      setActionMsg(
        `Đã cập nhật bước "${PROGRESS_STEP_LABELS[created.step]}" cho lịch hẹn ${created.bookingCode}.`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể cập nhật tiến trình Spa.'))
    },
  })

  const balanceMutation = useMutation({
    mutationFn: ({ code, provider }: { code: string; provider: 'CASH' | 'VNPAY' }) =>
      paymentApi.recordBookingBalancePayment(code, provider),
    onSuccess: (res, variables) => {
      queryClient.invalidateQueries({ queryKey: ['staff', 'bookings'] })
      queryClient.invalidateQueries({ queryKey: ['staff-booking', variables.code] })
      queryClient.invalidateQueries({ queryKey: ['admin', 'bookings'] })
      queryClient.invalidateQueries({ queryKey: ['admin', 'booking', variables.code] })
      setActionErr(null)
      if (variables.provider === 'VNPAY' && res.paymentUrl) {
        setBalanceVnpayInfo({ code: variables.code, url: res.paymentUrl })
        setActionMsg(
          `Đã tạo liên kết thanh toán VNPay 70% còn lại cho lịch ${variables.code}.`,
        )
      } else {
        setBalanceVnpayInfo(null)
        setActionMsg(
          `Đã thu đủ 70% tiền mặt (${formatVnd(res.payment.amount)}) cho lịch ${variables.code}.`,
        )
      }
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể thu nốt 70% còn lại.'))
    },
  })

  const todayBookings = todayQuery.data ?? []
  const listBookings = listQuery.data?.items ?? []
  const meta = listQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1
  const groomers = groomersQuery.data ?? []

  const selectedBooking = useMemo(() => {
    if (!selectedCode) {
      return null
    }
    return (
      todayBookings.find((b) => b.code === selectedCode) ??
      listBookings.find((b) => b.code === selectedCode) ??
      null
    )
  }, [listBookings, selectedCode, todayBookings])

  const selectedSteps = useMemo(() => {
    if (!selectedCode) {
      return []
    }
    return mergeBookingProgressList(progressByCode[selectedCode], staffProgressQuery.data)
  }, [progressByCode, selectedCode, staffProgressQuery.data])

  useEffect(() => {
    setProgressNote('')
    setProgressMediaUrl('')
    setPhotoUploadErr(null)
  }, [selectedCode])

  const allowedProgressSteps = useMemo(() => {
    if (!selectedBooking) {
      return []
    }
    if (selectedBooking.status === 'CHECKED_IN') {
      return CHECKED_IN_STEP_OPTIONS
    }
    if (selectedBooking.status === 'IN_PROGRESS') {
      return IN_PROGRESS_STEP_OPTIONS
    }
    return []
  }, [selectedBooking])

  useEffect(() => {
    if (allowedProgressSteps.length > 0 && !allowedProgressSteps.includes(progressStep)) {
      setProgressStep(allowedProgressSteps[0])
    }
  }, [allowedProgressSteps, progressStep])

  const handleProgressFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) {
      return
    }
    setPhotoUploadErr(null)
    setPhotoUploading(true)
    try {
      const secureUrl = await uploadApi.uploadImage(file, 'progress')
      setProgressMediaUrl(secureUrl)
    } catch (err) {
      setPhotoUploadErr(getApiErrorMessage(err, 'Không thể tải ảnh tiến trình lên Cloudinary.'))
    } finally {
      setPhotoUploading(false)
    }
  }

  const handleProgressSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!selectedBooking || allowedProgressSteps.length === 0) {
      return
    }
    setActionErr(null)
    addProgressMutation.mutate({
      code: selectedBooking.code,
      step: progressStep,
      note: progressNote,
      mediaUrl: progressMediaUrl,
    })
  }

  const renderBookingCard = (bk: BookingSummary) => {
    const remainingAmount = Math.max(0, bk.totalAmount - bk.paidAmount)
    const canCollectBalance =
      remainingAmount > 0 && BALANCE_ELIGIBLE_STATUSES.has(bk.status)
    const canStart = bk.status === 'CHECKED_IN'
    const isInProgress = bk.status === 'IN_PROGRESS'

    return (
      <article
        key={bk.id}
        className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-4"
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
            </div>
            <p className="text-xs text-[#4A636C]">
              <strong>{bk.serviceName}</strong> ({SERVICE_TYPE_LABELS[bk.serviceType]}) · Bé{' '}
              <strong>{bk.petName}</strong> · Groomer: <strong>{bk.groomerName}</strong> ·{' '}
              {formatBookingWindowVi(bk.startTime, bk.endTime)}
            </p>
            <p className="text-xs text-[#4A636C]">
              Tổng: <strong className="text-[#12303A]">{formatVnd(bk.totalAmount)}</strong> · Đã
              thanh toán: <strong className="text-[#047857]">{formatVnd(bk.paidAmount)}</strong> ·
              Còn lại:{' '}
              <strong
                className={
                  remainingAmount > 0 ? 'text-[var(--color-accent)]' : 'text-[#047857]'
                }
              >
                {formatVnd(remainingAmount)}
              </strong>
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() =>
                setSelectedCode((prev) => (prev === bk.code ? null : bk.code))
              }
              className={`inline-flex h-9 items-center gap-1.5 rounded-xl border px-3 text-xs font-semibold ${
                selectedCode === bk.code
                  ? 'border-[var(--color-primary)] bg-[var(--color-surface)] text-[var(--color-primary)]'
                  : 'border-[#12303A]/15 text-[#12303A] hover:bg-[var(--color-surface)]'
              }`}
            >
              <ClipboardList className="h-3.5 w-3.5 text-[var(--color-primary)]" />
              <span>Tiến trình Spa</span>
            </button>

            <button
              type="button"
              onClick={() => setSelectedPetId((prev) => (prev === bk.petId ? null : bk.petId))}
              className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
            >
              <PawPrint className="h-3.5 w-3.5 text-[var(--color-primary)]" />
              <span>Hồ sơ thú cưng</span>
            </button>

            {canStart && (
              <button
                type="button"
                disabled={startMutation.isPending}
                onClick={() => startMutation.mutate(bk.code)}
                className="btn-press inline-flex h-9 items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-3.5 text-xs font-semibold text-white disabled:opacity-50"
              >
                <Play className="h-3.5 w-3.5" />
                <span>Bắt đầu thực hiện</span>
              </button>
            )}

            {canCollectBalance && (
              <>
                <button
                  type="button"
                  disabled={balanceMutation.isPending}
                  onClick={() => balanceMutation.mutate({ code: bk.code, provider: 'CASH' })}
                  className="btn-press inline-flex h-9 items-center rounded-xl bg-[#047857] px-3.5 text-xs font-semibold text-white disabled:opacity-50"
                >
                  Thu nốt 70% (Tiền mặt)
                </button>
                <button
                  type="button"
                  disabled={balanceMutation.isPending}
                  onClick={() => balanceMutation.mutate({ code: bk.code, provider: 'VNPAY' })}
                  className="inline-flex h-9 items-center rounded-xl border border-[var(--color-primary)] px-3.5 text-xs font-semibold text-[var(--color-primary)] hover:bg-[var(--color-surface)] disabled:opacity-50"
                >
                  Thu nốt 70% (VNPay)
                </button>
              </>
            )}

            {isInProgress && (
              <button
                type="button"
                disabled={remainingAmount > 0 || completeMutation.isPending}
                onClick={() => completeMutation.mutate(bk.code)}
                className="btn-press inline-flex h-9 items-center gap-1.5 rounded-xl bg-[#12303A] px-3.5 text-xs font-semibold text-white disabled:cursor-not-allowed disabled:opacity-45"
              >
                <CheckCircle2 className="h-3.5 w-3.5" />
                <span>Hoàn thành dịch vụ</span>
              </button>
            )}
          </div>
        </div>

        {isInProgress && remainingAmount > 0 && (
          <p className="rounded-xl bg-[#FFF7E0] px-3 py-2 text-xs font-medium text-[#9A6B00]">
            Cần thu đủ 70% số tiền còn lại ({formatVnd(remainingAmount)}) trước khi hoàn thành dịch
            vụ.
          </p>
        )}

        {balanceVnpayInfo && balanceVnpayInfo.code === bk.code && (
          <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[var(--color-surface-alt)] px-3 py-2 text-xs">
            <span className="font-semibold text-[#12303A]">Link thanh toán VNPay 70%:</span>
            <a
              href={balanceVnpayInfo.url}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1 font-bold text-[var(--color-primary)] underline"
            >
              <span>Mở cổng VNPay</span>
              <ExternalLink className="h-3.5 w-3.5" />
            </a>
          </div>
        )}
      </article>
    )
  }

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Sparkles className="h-5 w-5" />
          </span>
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold text-[#12303A]">Lịch làm việc Groomer</h1>
              {wsConnected && (
                <span className="inline-flex items-center gap-1.5 rounded-full bg-[#DDF1EE] px-2.5 py-0.5 text-[11px] font-bold text-[#0E7C7B]">
                  <Radio className="h-3 w-3 animate-pulse" />
                  <span>Lịch trực tiếp</span>
                </span>
              )}
            </div>
            <p className="text-sm text-[#4A636C]">
              Theo dõi lịch hẹn hôm nay, kiểm tra hồ sơ thú cưng và hoàn tất quy trình Spa
            </p>
          </div>
        </div>

        {isAdmin && (
          <select
            aria-label="Chọn Groomer"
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

      {/* Spa Progress Panel */}
      {selectedBooking && (
        <section className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="font-mono text-base font-bold text-[#12303A]">
                Tiến trình Spa #{selectedBooking.code}
              </h2>
              <p className="text-xs text-[#4A636C]">
                Bé <strong>{selectedBooking.petName}</strong> · {selectedBooking.serviceName}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedCode(null)}
              className="rounded-lg border border-[#12303A]/15 bg-white px-3 py-1 text-xs font-semibold text-[#12303A]"
            >
              Đóng tiến trình
            </button>
          </div>

          <SpaProgressTimeline
            steps={selectedSteps}
            bookingStatus={selectedBooking.status}
            realtimeConnected={wsConnected}
            emptyMessage="Chưa có bước tiến trình nào được ghi nhận trong phiên làm việc này."
          />

          {allowedProgressSteps.length > 0 && (
            <form
              onSubmit={handleProgressSubmit}
              className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-3"
            >
              <h3 className="text-sm font-bold text-[#12303A]">Cập nhật tiến trình Spa</h3>

              <div className="grid gap-3 sm:grid-cols-2">
                <div>
                  <label
                    htmlFor="staff-progress-step"
                    className="mb-1 block text-xs font-bold text-[#12303A]"
                  >
                    Bước thực hiện
                  </label>
                  <select
                    id="staff-progress-step"
                    aria-label="Bước tiến trình Spa"
                    value={progressStep}
                    onChange={(e) => setProgressStep(e.target.value as BookingProgressStep)}
                    className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A]"
                  >
                    {allowedProgressSteps.map((step) => (
                      <option key={step} value={step}>
                        {PROGRESS_STEP_LABELS[step]}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label
                    htmlFor="staff-progress-photo"
                    className="mb-1 block text-xs font-bold text-[#12303A]"
                  >
                    Ảnh minh họa (tùy chọn)
                  </label>
                  <label className="inline-flex h-10 w-full cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-[#0E7C7B]/45 bg-[#DDF1EE]/35 px-3 text-xs font-semibold text-[#0E7C7B] hover:bg-[#DDF1EE]/60">
                    <ImagePlus className="h-4 w-4" />
                    <span>
                      {photoUploading ? 'Đang tải ảnh lên...' : 'Chọn ảnh từ thiết bị'}
                    </span>
                    <input
                      id="staff-progress-photo"
                      aria-label="Tải ảnh tiến trình Spa"
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      disabled={photoUploading}
                      onChange={handleProgressFileChange}
                      className="sr-only"
                    />
                  </label>
                </div>
              </div>

              {photoUploadErr && (
                <p role="alert" className="text-xs font-medium text-[#9A3412]">
                  {photoUploadErr}
                </p>
              )}

              {progressMediaUrl && (
                <div className="flex items-center gap-3 rounded-xl border border-[#12303A]/10 bg-[#FAFCFC] p-2.5">
                  <img
                    src={progressMediaUrl}
                    alt="Xem trước ảnh tiến trình"
                    className="h-16 w-20 rounded-lg object-cover"
                  />
                  <div className="flex-1 text-xs text-[#4A636C]">
                    <p className="font-semibold text-[#12303A]">Ảnh tiến trình đã tải lên</p>
                    <p className="truncate max-w-xs">{progressMediaUrl}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => setProgressMediaUrl('')}
                    className="inline-flex items-center gap-1 rounded-lg border border-[#FF7A59]/35 bg-[#FFF0EB] px-2.5 py-1 text-xs font-semibold text-[#9A3412]"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    <span>Xóa ảnh</span>
                  </button>
                </div>
              )}

              <div>
                <label
                  htmlFor="staff-progress-note"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Ghi chú cho khách hàng (tùy chọn)
                </label>
                <textarea
                  id="staff-progress-note"
                  aria-label="Ghi chú tiến trình"
                  rows={2}
                  value={progressNote}
                  onChange={(e) => setProgressNote(e.target.value)}
                  placeholder="Ví dụ: Bé đang tắm thảo dược dịu nhẹ, rất hợp tác..."
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-xs text-[#12303A]"
                />
              </div>

              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={photoUploading || addProgressMutation.isPending}
                  className="btn-press inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-50"
                >
                  {addProgressMutation.isPending ? 'Đang cập nhật...' : 'Cập nhật tiến trình'}
                </button>
              </div>
            </form>
          )}
        </section>
      )}

      {/* Pet Summary Panel */}
      {selectedPetId && (
        <section className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-5 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
              <PawPrint className="h-4 w-4 text-[var(--color-primary)]" />
              <h2>Tóm tắt hồ sơ thú cưng</h2>
            </div>
            <button
              type="button"
              onClick={() => setSelectedPetId(null)}
              className="rounded-lg border border-[#12303A]/15 bg-white px-3 py-1 text-xs font-semibold text-[#12303A]"
            >
              Đóng
            </button>
          </div>
          {petQuery.isLoading ? (
            <p className="text-xs text-[#4A636C]">Đang tải hồ sơ thú cưng...</p>
          ) : petQuery.isError || !petQuery.data ? (
            <p className="text-xs text-[#9A3412]">
              {getBookingErrorMessage(petQuery.error, 'Không thể tải hồ sơ thú cưng.')}
            </p>
          ) : (
            <div className="grid gap-3 rounded-2xl border border-[#12303A]/10 bg-white p-4 text-xs sm:grid-cols-2">
              <div>
                <p className="text-sm font-bold text-[#12303A]">{petQuery.data.name}</p>
                <p className="mt-0.5 text-[#4A636C]">
                  {SPECIES_LABELS[petQuery.data.species]}
                  {petQuery.data.breed ? ` · ${petQuery.data.breed}` : ''} ·{' '}
                  {petQuery.data.weightKg != null ? `${petQuery.data.weightKg} kg` : 'Chưa rõ kg'}
                  {petQuery.data.coatType ? ` · ${COAT_LABELS[petQuery.data.coatType]}` : ''}
                </p>
              </div>
              <div className="space-y-1 text-[#4A636C]">
                {petQuery.data.allergenTags.length > 0 && (
                  <p>
                    <strong className="text-[#12303A]">Dị ứng: </strong>
                    {petQuery.data.allergenTags.map((t) => ALLERGEN_LABELS[t]).join(', ')}
                  </p>
                )}
                {petQuery.data.allergies && (
                  <p>
                    <strong className="text-[#12303A]">Lưu ý dị ứng: </strong>
                    {petQuery.data.allergies}
                  </p>
                )}
                {petQuery.data.healthNotes && (
                  <p>
                    <strong className="text-[#12303A]">Ghi chú sức khỏe: </strong>
                    {petQuery.data.healthNotes}
                  </p>
                )}
              </div>
            </div>
          )}
        </section>
      )}

      {/* Today's schedule */}
      <section className="space-y-3">
        <div className="flex items-center gap-2">
          <CalendarCheck className="h-5 w-5 text-[var(--color-primary)]" />
          <h2 className="text-lg font-bold text-[#12303A]">Lịch hẹn hôm nay</h2>
        </div>

        {todayQuery.isLoading ? (
          <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-6 text-center text-xs font-semibold text-[#4A636C]">
            Đang tải lịch hẹn hôm nay...
          </div>
        ) : todayQuery.isError ? (
          <div role="alert" className="rounded-2xl bg-[#FFF0EB] p-4 text-xs text-[#9A3412]">
            {getBookingErrorMessage(todayQuery.error, 'Không thể tải lịch hôm nay.')}
          </div>
        ) : todayBookings.length === 0 ? (
          <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-6 text-center text-xs font-semibold text-[#4A636C]">
            Hôm nay chưa có lịch hẹn nào được phân công.
          </div>
        ) : (
          <div className="space-y-3">{todayBookings.map(renderBookingCard)}</div>
        )}
      </section>

      {/* Filterable full schedule */}
      <section className="space-y-3 pt-2">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-lg font-bold text-[#12303A]">Tất cả lịch được phân công</h2>
          <div className="flex flex-wrap gap-2">
            <select
              aria-label="Lọc trạng thái lịch Groomer"
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value as BookingStatus | '')
                setPage(0)
              }}
              className="h-9 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs"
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
              aria-label="Lọc theo ngày Groomer"
              value={dateFilter}
              onChange={(e) => {
                setDateFilter(e.target.value)
                setPage(0)
              }}
              className="h-9 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs"
            />
          </div>
        </div>

        {listQuery.isLoading ? (
          <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-6 text-center text-xs font-semibold text-[#4A636C]">
            Đang tải danh sách lịch làm việc...
          </div>
        ) : listBookings.length === 0 ? (
          <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-6 text-center text-xs font-semibold text-[#4A636C]">
            Không có lịch hẹn nào khớp bộ lọc.
          </div>
        ) : (
          <div className="space-y-3">{listBookings.map(renderBookingCard)}</div>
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
      </section>
    </div>
  )
}
