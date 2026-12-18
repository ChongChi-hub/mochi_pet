import { useSeasonalTheme } from '../themes/SeasonalContext'

const LIGHT_BULB_COLORS = ['#0E7C7B', '#FF7A59', '#FFC857', '#0E7C7B', '#FF7A59', '#FFC857']

export function SeasonalHeaderDecor({ hidden = false }: { hidden?: boolean }) {
  const { effectsEnabled } = useSeasonalTheme()

  if (hidden) {
    return null
  }

  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-x-0 -bottom-2.5 z-10 overflow-hidden"
    >
      <div className="mx-auto flex max-w-7xl items-start justify-between px-6">
        {Array.from({ length: 18 }).map((_, i) => {
          const color = LIGHT_BULB_COLORS[i % LIGHT_BULB_COLORS.length]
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
