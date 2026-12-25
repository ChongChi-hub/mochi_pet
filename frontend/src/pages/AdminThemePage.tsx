import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CheckCircle2,
  Flower2,
  Palette,
  Snowflake,
  Sparkles,
  Sun,
} from 'lucide-react'
import { getApiErrorMessage } from '../lib/api'
import { themeApi } from '../lib/themeApi'
import { SEASON_LIST } from '../themes/registry'
import { useSeasonalTheme } from '../themes/SeasonalContext'
import type { SeasonId, SeasonalThemeConfig } from '../themes/types'

function getEffectLabel(theme: SeasonalThemeConfig): string {
  if (theme.effect === 'snow') return 'Bông tuyết pha lê rơi'
  if (theme.effect === 'petals') return 'Hoa mai & hoa đào 5 cánh'
  return 'Không hiệu ứng rơi'
}

function getDecorLabel(theme: SeasonalThemeConfig): string {
  if (theme.decorationStyle === 'garland-lights') {
    return 'Trái châu, sao vàng & cây thông Noel'
  }
  if (theme.decorationStyle === 'lanterns') {
    return 'Đèn lồng Tết, bao lì xì & pháo hoa'
  }
  return 'Thanh điều hướng gọn nhẹ'
}

function ThemeIcon({ seasonId }: { seasonId: SeasonId }) {
  if (seasonId === 'christmas') {
    return <Snowflake className="h-5 w-5" />
  }
  if (seasonId === 'new_year') {
    return <Flower2 className="h-5 w-5" />
  }
  return <Sun className="h-5 w-5" />
}

export function AdminThemePage() {
  const queryClient = useQueryClient()
  const { theme: activeTheme } = useSeasonalTheme()

  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [pendingThemeId, setPendingThemeId] = useState<SeasonId | null>(null)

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
            Giao diện toàn hệ thống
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

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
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
                  {/* Top announcement strip preview */}
                  <div
                    className="flex items-center justify-between px-3 py-1.5 text-[10px] font-bold text-white"
                    style={{
                      background: option.announcement?.gradient ?? option.tokens.darkSurface,
                    }}
                  >
                    <span>
                      {option.id === 'christmas'
                        ? '🎄 Giáng Sinh An Lành'
                        : option.id === 'new_year'
                          ? '🏮 Chúc Mừng Năm Mới'
                          : '🐾 Mochi Pet Tiêu Chuẩn'}
                    </span>
                    <span
                      className="rounded-full px-2 py-0.5 text-[9px]"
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
                        <span>{option.shortLabel}</span>
                      </span>
                      <span className="text-base" aria-hidden="true">
                        {option.id === 'christmas'
                          ? '❄️🎁'
                          : option.id === 'new_year'
                            ? '🧧🎆'
                            : '☀️🐾'}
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
                    <dt className="font-medium">Hiệu ứng nền</dt>
                    <dd className="font-semibold text-[#12303A]">{getEffectLabel(option)}</dd>
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <dt className="font-medium">Trang trí lễ hội</dt>
                    <dd className="text-right font-semibold text-[#12303A]">
                      {getDecorLabel(option)}
                    </dd>
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <dt className="font-medium">Banner thông báo</dt>
                    <dd className="font-semibold text-[#12303A]">
                      {option.announcement ? option.announcement.pill : 'Ẩn banner lễ hội'}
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
                    ? 'cursor-default bg-[#E2E8F0] text-[#475569]'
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
