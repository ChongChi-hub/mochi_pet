import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CalendarDays,
  CheckCircle2,
  Flag,
  Flower2,
  Landmark,
  MoonStar,
  Palette,
  PartyPopper,
  Snowflake,
  Sparkles,
  Sun,
} from 'lucide-react'
import { getApiErrorMessage } from '../../lib/api'
import { themeApi } from '../../lib/themeApi'
import { SEASON_LIST } from '../../themes/registry'
import { useSeasonalTheme } from '../../themes/SeasonalContext'
import type { SeasonId, SeasonalThemeConfig } from '../../themes/types'

const EFFECT_LABELS: Record<SeasonalThemeConfig['effect'], string> = {
  none: 'Không hiệu ứng rơi',
  snow: 'Bông tuyết pha lê rơi',
  petals: 'Hoa mai & hoa đào 5 cánh',
  'countdown-fireworks': 'Ngôi sao vàng & kim tuyến giao thừa',
  'gold-embers': 'Ánh vàng đồng & cánh sen',
  'confetti-stars': 'Ngôi sao 5 cánh & pháo giấy',
  'lantern-glow': 'Đốm sáng hoa đăng & sao trăng',
  'lotus-petals': 'Cánh hoa sen hồng & ánh tơ vàng',
}

const DECOR_LABELS: Record<SeasonalThemeConfig['decorationStyle'], string> = {
  none: 'Thanh điều hướng gọn nhẹ',
  'garland-lights': 'Trái châu, sao vàng & cây thông Noel',
  lanterns: 'Đèn lồng Tết, khánh Phúc & lì xì',
  'countdown-bunting': 'Dây sao kim tuyến & huy hiệu 1/1',
  'hung-kings-flags': 'Cờ hội ngũ sắc & trống đồng Đông Sơn',
  'national-bunting': 'Dây cờ đỏ sao vàng & cờ lễ hội 2/9',
  'star-lanterns': 'Đèn ông sao 5 cánh & đèn lồng đêm trăng',
  'lotus-conical': 'Dây hoa sen hồng & nón lá Việt Nam',
}

interface HolidaySuggestion {
  seasonId: Exclude<SeasonId, 'default'>
  label: string
  startIso: string
  endIso: string
}

const HOLIDAY_WINDOWS: HolidaySuggestion[] = [
  { seasonId: 'christmas', label: 'Giáng Sinh (24–25/12)', startIso: '2026-12-10', endIso: '2026-12-27' },
  { seasonId: 'new_year', label: 'Tết Dương Lịch (1/1)', startIso: '2026-12-28', endIso: '2027-01-05' },
  { seasonId: 'tet_nguyen_dan', label: 'Tết Nguyên Đán Đinh Mùi', startIso: '2027-01-25', endIso: '2027-02-20' },
  { seasonId: 'hung_kings', label: 'Giỗ Tổ Hùng Vương (10/3 ÂL)', startIso: '2027-04-10', endIso: '2027-04-18' },
  { seasonId: 'mid_autumn', label: 'Quốc tế Thiếu nhi (1/6)', startIso: '2027-05-25', endIso: '2027-06-03' },
  { seasonId: 'national_day', label: 'Quốc Khánh (2/9)', startIso: '2027-08-25', endIso: '2027-09-05' },
  { seasonId: 'mid_autumn', label: 'Tết Trung Thu (15/8 ÂL)', startIso: '2027-09-06', endIso: '2027-09-20' },
  { seasonId: 'vietnam_culture', label: 'Ngày Văn Hóa Việt Nam (24/11)', startIso: '2027-11-18', endIso: '2027-11-28' },
]

function getSuggestedHoliday(todayIso: string): HolidaySuggestion | null {
  const active = HOLIDAY_WINDOWS.find((w) => todayIso >= w.startIso && todayIso <= w.endIso)
  if (active) return active
  return HOLIDAY_WINDOWS.find((w) => w.startIso >= todayIso) ?? HOLIDAY_WINDOWS[0] ?? null
}

function ThemeIcon({ seasonId }: { seasonId: SeasonId }) {
  switch (seasonId) {
    case 'christmas':
      return <Snowflake className="h-5 w-5" />
    case 'new_year':
      return <PartyPopper className="h-5 w-5" />
    case 'tet_nguyen_dan':
      return <Flower2 className="h-5 w-5" />
    case 'hung_kings':
      return <Landmark className="h-5 w-5" />
    case 'national_day':
      return <Flag className="h-5 w-5" />
    case 'mid_autumn':
      return <MoonStar className="h-5 w-5" />
    case 'vietnam_culture':
      return <Sparkles className="h-5 w-5" />
    default:
      return <Sun className="h-5 w-5" />
  }
}

export function AdminThemePage() {
  const queryClient = useQueryClient()
  const { theme: activeTheme } = useSeasonalTheme()

  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [pendingThemeId, setPendingThemeId] = useState<SeasonId | null>(null)

  const todayIso = new Date().toISOString().slice(0, 10)
  const suggestedHoliday = getSuggestedHoliday(todayIso)

  const updateMutation = useMutation({
    mutationFn: (seasonId: SeasonId) => themeApi.updateActiveTheme(seasonId),
    onMutate: (seasonId) => {
      setPendingThemeId(seasonId)
      setActionMsg(null)
      setActionErr(null)
    },
    onSuccess: (updated) => {
      queryClient.setQueryData(['site-theme'], updated)
      const matched = SEASON_LIST.find((item) => item.id === updated.activeTheme)
      setActionMsg(
        `Đã chuyển toàn bộ giao diện cửa hàng sang chủ đề "${matched?.label ?? updated.activeTheme}".`,
      )
    },
    onError: (err) => {
      setActionErr(
        getApiErrorMessage(
          err,
          'Không thể cập nhật chủ đề giao diện lúc này. Vui lòng thử lại.',
        ),
      )
    },
    onSettled: () => {
      setPendingThemeId(null)
    },
  })

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-3 rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:flex-row sm:items-center sm:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--color-surface)] px-3 py-1 text-xs font-bold text-[var(--color-primary)]">
            <Palette className="h-3.5 w-3.5" />
            Giao diện toàn hệ thống ({SEASON_LIST.length} chủ đề)
          </span>
          <h1 className="mt-2 font-serif text-2xl font-bold text-[#12303A] sm:text-3xl">
            Chủ đề &amp; Không khí lễ hội
          </h1>
          <p className="mt-1 text-sm text-[#46616A]">
            Chọn chủ đề đang hiển thị cho toàn bộ trang chủ, bảng màu, họa tiết trang trí, biểu tượng logo và hiệu ứng mùa lễ hội.
          </p>
        </div>

        <div className="shrink-0 rounded-2xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] px-4 py-3 text-sm">
          <div className="text-xs font-semibold text-[#46616A]">Chủ đề đang bật</div>
          <div className="mt-0.5 flex items-center gap-2 font-bold text-[var(--color-primary)]">
            <ThemeIcon seasonId={activeTheme.id} />
            <span>{activeTheme.label}</span>
          </div>
        </div>
      </div>

      {suggestedHoliday && suggestedHoliday.seasonId !== activeTheme.id && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#12303A]/12 bg-[#FFFBEB] px-4 py-3 text-sm">
          <div className="flex items-center gap-2.5 text-[#78350F]">
            <CalendarDays className="h-4 w-4 shrink-0" />
            <span>
              Gợi ý theo lịch lễ: <strong>{suggestedHoliday.label}</strong> (từ{' '}
              {suggestedHoliday.startIso} đến {suggestedHoliday.endIso})
            </span>
          </div>
          <button
            type="button"
            disabled={updateMutation.isPending}
            onClick={() => updateMutation.mutate(suggestedHoliday.seasonId)}
            className="inline-flex h-9 items-center gap-1.5 rounded-xl bg-[#12303A] px-3.5 text-xs font-semibold text-white hover:bg-[#0B6B6A] disabled:opacity-50"
          >
            <Sparkles className="h-3.5 w-3.5" />
            <span>Bật nhanh chủ đề này</span>
          </button>
        </div>
      )}

      {actionMsg && (
        <div
          role="status"
          className="flex items-center gap-2.5 rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-900"
        >
          <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />
          <span>{actionMsg}</span>
        </div>
      )}

      {actionErr && (
        <div
          role="alert"
          className="flex items-center gap-2.5 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-900"
        >
          <AlertTriangle className="h-4 w-4 shrink-0 text-red-600" />
          <span>{actionErr}</span>
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2 xl:grid-cols-3">
        {SEASON_LIST.map((option) => {
          const isCurrent = activeTheme.id === option.id
          const isSubmittingThis = updateMutation.isPending && pendingThemeId === option.id

          return (
            <article
              key={option.id}
              data-testid={`theme-card-${option.id}`}
              className={`flex flex-col justify-between overflow-hidden rounded-3xl border bg-white p-6 shadow-sm transition-all ${
                isCurrent
                  ? 'border-[var(--color-primary)] ring-2 ring-[var(--color-primary)]/20'
                  : 'border-[#12303A]/12 hover:border-[#12303A]/25 hover:shadow-md'
              }`}
            >
              <div>
                {/* Live mini storefront preview */}
                <div
                  className="mb-5 overflow-hidden rounded-2xl border"
                  style={{
                    backgroundColor: option.tokens.heroBg,
                    borderColor: option.tokens.headerAccentBorder,
                  }}
                >
                  <div
                    className="flex items-center justify-between gap-2 px-3 py-1.5 text-[10px] font-bold text-white"
                    style={{
                      background: option.announcement?.gradient ?? option.tokens.darkSurface,
                    }}
                  >
                    <span className="truncate">{option.shortLabel}</span>
                    <span
                      className="shrink-0 rounded-full px-2 py-0.5 text-[9px]"
                      style={{
                        backgroundColor: option.tokens.badge,
                        color: option.tokens.ink,
                      }}
                    >
                      {option.promoTag}
                    </span>
                  </div>

                  <div className="p-4">
                    <div className="flex items-center justify-between gap-2">
                      <span
                        className="inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-bold"
                        style={{
                          backgroundColor: option.tokens.surface,
                          color: option.tokens.primary,
                        }}
                      >
                        <ThemeIcon seasonId={option.id} />
                        <span>{option.calendarHint}</span>
                      </span>
                      <span className="text-base" aria-hidden="true">
                        {option.previewEmoji}
                      </span>
                    </div>

                    <p
                      className="mt-3 line-clamp-2 font-serif text-sm font-bold leading-snug"
                      style={{ color: option.tokens.ink }}
                    >
                      {option.hero.headline}
                    </p>

                    <div className="mt-3 flex flex-wrap items-center gap-1.5">
                      <span
                        className="rounded-lg px-2 py-1 text-[10px] font-semibold text-white"
                        style={{ backgroundColor: option.tokens.primary }}
                      >
                        Màu chính
                      </span>
                      <span
                        className="rounded-lg px-2 py-1 text-[10px] font-semibold text-white"
                        style={{ backgroundColor: option.tokens.accent }}
                      >
                        Điểm nhấn
                      </span>
                      <span
                        className="rounded-lg px-2 py-1 text-[10px] font-semibold text-white"
                        style={{ backgroundColor: option.tokens.darkSurface }}
                      >
                        Footer tối
                      </span>
                    </div>
                  </div>
                </div>

                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h2 className="font-serif text-xl font-bold text-[#12303A]">
                      {option.label}
                    </h2>
                    <p className="mt-1.5 text-sm leading-relaxed text-[#46616A]">
                      {option.description}
                    </p>
                  </div>
                  {isCurrent && (
                    <span className="shrink-0 rounded-full bg-emerald-100 px-2.5 py-1 text-xs font-bold text-emerald-800">
                      Đang bật
                    </span>
                  )}
                </div>

                <dl className="mt-4 space-y-2 rounded-2xl bg-[#F8FAFC] p-3.5 text-xs text-[#46616A]">
                  <div className="flex items-center justify-between gap-2">
                    <dt className="font-medium">Thời điểm</dt>
                    <dd className="font-semibold text-[#12303A]">{option.calendarHint}</dd>
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <dt className="font-medium">Hiệu ứng nền</dt>
                    <dd className="text-right font-semibold text-[#12303A]">
                      {EFFECT_LABELS[option.effect]}
                    </dd>
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <dt className="font-medium">Trang trí lễ hội</dt>
                    <dd className="text-right font-semibold text-[#12303A]">
                      {DECOR_LABELS[option.decorationStyle]}
                    </dd>
                  </div>
                </dl>
              </div>

              <button
                type="button"
                disabled={isCurrent || updateMutation.isPending}
                onClick={() => updateMutation.mutate(option.id)}
                className={`mt-5 inline-flex h-11 w-full items-center justify-center gap-2 rounded-xl px-4 text-sm font-semibold transition-colors ${
                  isCurrent
                    ? 'cursor-default bg-[#E2E8F0] text-[#334155]'
                    : 'bg-[#12303A] text-white hover:bg-[#0B6B6A] disabled:opacity-60'
                }`}
              >
                {isCurrent ? (
                  <>
                    <CheckCircle2 className="h-4 w-4" />
                    <span>Đang áp dụng</span>
                  </>
                ) : isSubmittingThis ? (
                  <span>Đang chuyển chủ đề...</span>
                ) : (
                  <>
                    <Sparkles className="h-4 w-4" />
                    <span>Áp dụng chủ đề này</span>
                  </>
                )}
              </button>
            </article>
          )
        })}
      </div>
    </div>
  )
}
