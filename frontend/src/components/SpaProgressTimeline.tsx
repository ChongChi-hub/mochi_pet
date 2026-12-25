import { CheckCircle2, Clock, ExternalLink, Radio, Sparkles } from 'lucide-react'
import { optimizeCloudinaryImageUrl } from '../lib/imageUrl'
import {
  PROGRESS_STEP_LABELS,
  PROGRESS_STEP_ORDER,
  type BookingProgress,
  type BookingProgressStep,
  type BookingStatus,
} from '../types/booking'
import { formatDateTimeVi } from '../types/commerce'

/**
 * Validates that a progress photo URL uses http://, https://, or a safe relative / path.
 */
export function isSafeProgressMediaUrl(rawUrl: string | null | undefined): rawUrl is string {
  if (!rawUrl) {
    return false
  }
  const trimmed = rawUrl.trim()
  if (!trimmed) {
    return false
  }
  const lower = trimmed.toLowerCase()
  if (lower.startsWith('http://') || lower.startsWith('https://')) {
    try {
      const parsed = new URL(trimmed)
      return Boolean(parsed.host)
    } catch {
      return false
    }
  }
  return trimmed.startsWith('/') && !trimmed.startsWith('//')
}

interface SpaProgressTimelineProps {
  steps?: BookingProgress[]
  bookingStatus?: BookingStatus
  realtimeConnected?: boolean
  emptyMessage?: string
  title?: string
}

/**
 * Displays the 5-step realtime spa progress timeline with timestamps, groomer notes, and photos.
 */
export function SpaProgressTimeline({
  steps = [],
  bookingStatus,
  realtimeConnected = false,
  emptyMessage = 'Chưa có cập nhật tiến trình Spa nào. Các bước thực hiện sẽ hiển thị trực tiếp tại đây.',
  title = 'Tiến trình chăm sóc Spa',
}: SpaProgressTimelineProps) {
  const entriesByStep = new Map<BookingProgressStep, BookingProgress[]>()
  for (const step of PROGRESS_STEP_ORDER) {
    entriesByStep.set(step, [])
  }
  for (const entry of steps) {
    const list = entriesByStep.get(entry.step)
    if (list) {
      list.push(entry)
    }
  }

  const reachedIndex = steps.reduce((maxIdx, item) => {
    const idx = PROGRESS_STEP_ORDER.indexOf(item.step)
    return idx > maxIdx ? idx : maxIdx
  }, -1)

  return (
    <section
      aria-label={title}
      className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-4 sm:p-6"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-[#0B6B6A]" />
          <h2 className="text-base font-bold text-[#12303A]">{title}</h2>
        </div>

        {realtimeConnected && (
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#DDF1EE] px-3 py-1 text-[11px] font-bold text-[#0B6B6A]">
            <Radio className="h-3 w-3 animate-pulse" />
            <span>Trực tiếp</span>
          </span>
        )}
      </div>

      {steps.length === 0 && (
        <p className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] px-4 py-3 text-xs text-[#4A636C]">
          {bookingStatus === 'PENDING_DEPOSIT'
            ? 'Lịch hẹn đang chờ thanh toán cọc 30%. Tiến trình Spa sẽ cập nhật khi bé check-in tại Mochi Pet.'
            : emptyMessage}
        </p>
      )}

      <ol className="relative space-y-4 border-l-2 border-[#DDF1EE] pl-5">
        {PROGRESS_STEP_ORDER.map((step, index) => {
          const stepEntries = entriesByStep.get(step) ?? []
          const isCompleted = stepEntries.length > 0 || index <= reachedIndex
          const isLatest = index === reachedIndex && reachedIndex >= 0

          return (
            <li key={step} className="relative">
              <span
                className={`absolute -left-[29px] top-0.5 flex h-5 w-5 items-center justify-center rounded-full border-2 ${
                  isCompleted
                    ? 'border-[#0B6B6A] bg-[#0B6B6A] text-white'
                    : 'border-[#12303A]/20 bg-white text-[#4A636C]'
                }`}
              >
                {isCompleted ? (
                  <CheckCircle2 className="h-3 w-3" />
                ) : (
                  <Clock className="h-2.5 w-2.5" />
                )}
              </span>

              <div className="space-y-2">
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`text-sm font-bold ${
                      isCompleted ? 'text-[#12303A]' : 'text-[#4A636C]'
                    }`}
                  >
                    {PROGRESS_STEP_LABELS[step]}
                  </span>
                  {isLatest && (
                    <span className="rounded-full bg-[#FFF7E0] px-2.5 py-0.5 text-[11px] font-bold text-[#78350F]">
                      Mới nhất
                    </span>
                  )}
                  {!isCompleted && (
                    <span className="text-[11px] text-[#4A636C]">Chưa thực hiện</span>
                  )}
                </div>

                {stepEntries.length > 0 && (
                  <div className="space-y-2.5">
                    {stepEntries.map((entry) => {
                      const safePhotoUrl = isSafeProgressMediaUrl(entry.mediaUrl)
                        ? entry.mediaUrl.trim()
                        : null

                      return (
                        <div
                          key={entry.id}
                          className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-3.5 text-xs space-y-2"
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2 text-[#4A636C]">
                            <span>
                              Cập nhật bởi{' '}
                              <strong className="text-[#12303A]">
                                {entry.updatedByName ?? 'Nhân viên Mochi Pet'}
                              </strong>
                            </span>
                            <time dateTime={entry.createdAt} className="font-medium">
                              {formatDateTimeVi(entry.createdAt)}
                            </time>
                          </div>

                          {entry.note && (
                            <p className="text-sm leading-relaxed text-[#12303A]">{entry.note}</p>
                          )}

                          {safePhotoUrl && (
                            <div className="pt-1">
                              <a
                                href={safePhotoUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="group inline-flex flex-col gap-1.5"
                              >
                                <img
                                  src={optimizeCloudinaryImageUrl(safePhotoUrl, 480) ?? safePhotoUrl}
                                  alt={`Ảnh tiến trình ${PROGRESS_STEP_LABELS[entry.step]}`}
                                  width={192}
                                  height={144}
                                  loading="lazy"
                                  decoding="async"
                                  className="h-36 w-48 rounded-xl border border-[#12303A]/10 object-cover transition-transform group-hover:scale-[1.01]"
                                />
                                <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#0B6B6A] group-hover:underline">
                                  <span>Xem ảnh kích thước đầy đủ</span>
                                  <ExternalLink className="h-3 w-3" />
                                </span>
                              </a>
                            </div>
                          )}
                        </div>
                      )
                    })}
                  </div>
                )}
              </div>
            </li>
          )
        })}
      </ol>
    </section>
  )
}
