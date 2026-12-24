import { useSeasonalTheme } from '../themes/SeasonalContext'

const GARLAND_BULB_COLORS = ['#0E7C7B', '#FF7A59', '#FFC857', '#0E7C7B', '#FF7A59', '#FFC857']
const LANTERN_COLORS = ['#DC2626', '#F59E0B', '#B91C1C', '#FBBF24']

export function SeasonalHeaderDecor({ hidden = false }: { hidden?: boolean }) {
  const { theme, effectsEnabled } = useSeasonalTheme()

  if (hidden || theme.decorationStyle === 'none') {
    return null
  }

  if (theme.decorationStyle === 'lanterns') {
    return (
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 -bottom-3.5 z-10 overflow-hidden"
      >
        <div className="mx-auto flex max-w-7xl items-start justify-between px-8">
          {Array.from({ length: 14 }).map((_, i) => {
            const color = LANTERN_COLORS[i % LANTERN_COLORS.length]
            return (
              <span
                key={i}
                className={`flex flex-col items-center ${effectsEnabled ? 'animate-bulb' : ''}`}
                style={{ animationDelay: `${(i % 5) * 0.35}s` }}
              >
                <span className="h-1.5 w-0.5 bg-[#991B1B]/45" />
                <span
                  className="h-3 w-2.5 rounded-full border border-[#FDE68A]"
                  style={{
                    backgroundColor: color,
                    boxShadow: effectsEnabled ? `0 2px 10px ${color}99` : 'none',
                  }}
                />
                <span className="h-1 w-0.5 bg-[#F59E0B]" />
              </span>
            )
          })}
        </div>
      </div>
    )
  }

  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-x-0 -bottom-2.5 z-10 overflow-hidden"
    >
      <div className="mx-auto flex max-w-7xl items-start justify-between px-6">
        {Array.from({ length: 18 }).map((_, i) => {
          const color = GARLAND_BULB_COLORS[i % GARLAND_BULB_COLORS.length]
          return (
            <span
              key={i}
              className={`flex flex-col items-center ${effectsEnabled ? 'animate-bulb' : ''}`}
              style={{ animationDelay: `${(i % 6) * 0.35}s` }}
            >
              <span className="h-1.5 w-0.5 bg-[#12303A]/25" />
              <span
                className="h-2.5 w-2 rounded-full"
                style={{
                  backgroundColor: color,
                  boxShadow: effectsEnabled ? `0 2px 8px ${color}88` : 'none',
                }}
              />
            </span>
          )
        })}
      </div>
    </div>
  )
}
