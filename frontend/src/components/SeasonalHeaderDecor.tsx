import type { ReactNode } from 'react'
import { useSeasonalTheme } from '../themes/SeasonalContext'
import type { SeasonalDecorationStyle } from '../themes/types'

const DECOR_ITEMS_COUNT = 12

function StarSvg({ fill }: { fill: string }) {
  return (
    <svg width="14" height="14" viewBox="0 0 24 24" fill={fill} aria-hidden="true">
      <polygon points="12,2 15,9 22,9 16.5,14 18.5,21 12,17 5.5,21 7.5,14 2,9 9,9" />
    </svg>
  )
}

function renderDecorItem(
  style: Exclude<SeasonalDecorationStyle, 'none'>,
  index: number,
  effectsEnabled: boolean,
): ReactNode {
  if (style === 'lanterns') {
    const isLuckyCharm = index % 3 === 1
    return (
      <>
        <span className="h-2 w-0.5 bg-[#B91C1C]" />
        {isLuckyCharm ? (
          <span className="flex flex-col items-center">
            <span className="flex h-4 w-4 rotate-45 items-center justify-center rounded-[2px] border border-[#FDE047] bg-[#DC2626] shadow-sm">
              <span className="h-1.5 w-1.5 rounded-xs bg-[#FDE047]" />
            </span>
            <span className="mt-0.5 h-2 w-0.5 bg-[#D97706]" />
          </span>
        ) : (
          <span className="flex flex-col items-center">
            <span className="h-1 w-2.5 rounded-t-sm bg-[#F59E0B]" />
            <span
              className="flex h-4 w-4 items-center justify-center rounded-full border border-[#FDE047]/80 bg-gradient-to-b from-[#EF4444] to-[#B91C1C]"
              style={{
                boxShadow: effectsEnabled ? '0 3px 10px rgba(220, 38, 38, 0.55)' : 'none',
              }}
            >
              <span className="h-3 w-1.5 rounded-full border border-[#FDE047]/45" />
            </span>
            <span className="h-0.5 w-2 bg-[#F59E0B]" />
            <span className="h-2 w-0.5 bg-[#DC2626]" />
          </span>
        )}
      </>
    )
  }

  if (style === 'garland-lights') {
    const kind = index % 3
    return (
      <>
        <span className="h-1.5 w-0.5 bg-[#166534]" />
        {kind === 0 && (
          <span
            className="flex h-3.5 w-3.5 items-center justify-center rounded-full border border-[#FDE047]/80 bg-[#DC2626]"
            style={{
              boxShadow: effectsEnabled ? '0 2px 10px rgba(220, 38, 38, 0.5)' : 'none',
            }}
          >
            <span className="h-1 w-1 rounded-full bg-white/75" />
          </span>
        )}
        {kind === 1 && (
          <span
            className="h-3.5 w-2.5 rounded-full border border-[#DCFCE7] bg-[#166534]"
            style={{
              boxShadow: effectsEnabled ? '0 2px 10px rgba(22, 101, 52, 0.45)' : 'none',
            }}
          />
        )}
        {kind === 2 && <StarSvg fill="#EAB308" />}
      </>
    )
  }

  if (style === 'countdown-bunting') {
    const isStar = index % 2 === 0
    return (
      <>
        <span className="h-1.5 w-0.5 bg-[#1D4ED8]" />
        {isStar ? (
          <StarSvg fill="#F59E0B" />
        ) : (
          <span className="flex h-3.5 w-3.5 items-center justify-center rounded-full border border-[#FDE047] bg-[#1D4ED8]">
            <span className="h-1.5 w-1.5 rounded-full bg-[#FDE047]" />
          </span>
        )}
      </>
    )
  }

  if (style === 'hung-kings-flags') {
    const palette = ['#991B1B', '#D97706', '#15803D', '#C2410C', '#6D28D9']
    const color = palette[index % palette.length]
    const isDrum = index === 0 || index === DECOR_ITEMS_COUNT - 1
    return (
      <>
        <span className="h-1.5 w-0.5 bg-[#92400E]" />
        {isDrum ? (
          <span className="flex h-4 w-4 items-center justify-center rounded-full border border-[#FCD34D] bg-[#92400E]">
            <span className="h-1.5 w-1.5 rounded-full bg-[#FEF3C7]" />
          </span>
        ) : (
          <span
            className="h-3.5 w-3"
            style={{
              backgroundColor: color,
              clipPath: 'polygon(0 0, 100% 0, 50% 100%)',
            }}
          />
        )}
      </>
    )
  }

  if (style === 'national-bunting') {
    const isFlag = index % 2 === 0
    return (
      <>
        <span className="h-1.5 w-0.5 bg-[#991B1B]" />
        {isFlag ? (
          <span className="flex h-3.5 w-5 items-center justify-center rounded-[2px] border border-[#FACC15]/70 bg-[#B91C1C] shadow-xs">
            <svg width="9" height="9" viewBox="0 0 24 24" fill="#FACC15" aria-hidden="true">
              <polygon points="12,2 15,9 22,9 16.5,14 18.5,21 12,17 5.5,21 7.5,14 2,9 9,9" />
            </svg>
          </span>
        ) : (
          <span
            className="h-3.5 w-3"
            style={{
              backgroundColor: index % 4 === 1 ? '#FACC15' : '#DC2626',
              clipPath: 'polygon(0 0, 100% 0, 50% 100%)',
            }}
          />
        )}
      </>
    )
  }

  if (style === 'star-lanterns') {
    const isStarLantern = index % 2 === 0
    return (
      <>
        <span className="h-1.5 w-0.5 bg-[#4338CA]" />
        {isStarLantern ? (
          <span
            className="flex h-4 w-4 items-center justify-center rounded-full border border-[#FDE047] bg-[#C2410C]"
            style={{
              boxShadow: effectsEnabled ? '0 2px 10px rgba(245, 158, 11, 0.55)' : 'none',
            }}
          >
            <svg width="9" height="9" viewBox="0 0 24 24" fill="#FDE047" aria-hidden="true">
              <polygon points="12,2 15,9 22,9 16.5,14 18.5,21 12,17 5.5,21 7.5,14 2,9 9,9" />
            </svg>
          </span>
        ) : (
          <span className="flex flex-col items-center">
            <span className="h-3 w-3.5 rounded-full border border-[#FDE047]/80 bg-[#4338CA]" />
            <span className="h-1.5 w-0.5 bg-[#F59E0B]" />
          </span>
        )}
      </>
    )
  }

  // lotus-conical
  const isLotus = index % 2 === 0
  return (
    <>
      <span className="h-1.5 w-0.5 bg-[#0E635D]" />
      {isLotus ? (
        <span className="flex h-3.5 w-4 items-center justify-center rounded-full border border-[#FCD34D]/80 bg-[#BE185D]">
          <span className="h-1.5 w-1.5 rounded-full bg-[#FDE68A]" />
        </span>
      ) : (
        <span
          className="h-3 w-4 border-b border-[#92400E] bg-[#FDE68A]"
          style={{
            clipPath: 'polygon(50% 0, 100% 100%, 0 100%)',
          }}
        />
      )}
    </>
  )
}

export function SeasonalHeaderDecor({ hidden = false }: { hidden?: boolean }) {
  const { theme, effectsEnabled } = useSeasonalTheme()

  if (hidden || theme.decorationStyle === 'none') {
    return null
  }

  const style = theme.decorationStyle

  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-x-0 -bottom-6 z-10 overflow-hidden"
    >
      <div className="mx-auto flex max-w-7xl items-start justify-between px-4 sm:px-8">
        {Array.from({ length: DECOR_ITEMS_COUNT }).map((_, i) => (
          <span
            key={i}
            className={`flex flex-col items-center ${effectsEnabled ? 'animate-bulb' : ''}`}
            style={{ animationDelay: `${(i % 5) * 0.3}s` }}
          >
            {renderDecorItem(style, i, effectsEnabled)}
          </span>
        ))}
      </div>
    </div>
  )
}
