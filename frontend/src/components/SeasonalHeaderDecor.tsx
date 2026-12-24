import { useSeasonalTheme } from '../themes/SeasonalContext'

export function SeasonalHeaderDecor({ hidden = false }: { hidden?: boolean }) {
  const { theme, effectsEnabled } = useSeasonalTheme()

  if (hidden || theme.decorationStyle === 'none') {
    return null
  }

  if (theme.decorationStyle === 'lanterns') {
    return (
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 -bottom-6 z-10 overflow-hidden"
      >
        {/* Red silk festoon cord */}
        <div className="mx-auto flex max-w-7xl items-start justify-between px-4 sm:px-8">
          {Array.from({ length: 12 }).map((_, i) => {
            const isLuckyCharm = i % 3 === 1
            return (
              <span
                key={i}
                className={`flex flex-col items-center ${effectsEnabled ? 'animate-bulb' : ''}`}
                style={{ animationDelay: `${(i % 5) * 0.3}s` }}
              >
                <span className="h-2 w-0.5 bg-[#B91C1C]" />
                {isLuckyCharm ? (
                  <span className="flex flex-col items-center">
                    <span className="flex h-4 w-4 rotate-45 items-center justify-center rounded-[2px] border border-[#FDE047] bg-[#DC2626] shadow-sm">
                      <span className="-rotate-45 text-[7px] font-bold text-[#FDE047]">
                        Phúc
                      </span>
                    </span>
                    <span className="mt-0.5 h-2 w-0.5 bg-[#D97706]" />
                  </span>
                ) : (
                  <span className="flex flex-col items-center">
                    {/* Golden cap */}
                    <span className="h-1 w-2.5 rounded-t-sm bg-[#F59E0B]" />
                    {/* Pleated red lantern body */}
                    <span
                      className="flex h-4 w-4 items-center justify-center rounded-full border border-[#FDE047]/80 bg-gradient-to-b from-[#EF4444] to-[#B91C1C]"
                      style={{
                        boxShadow: effectsEnabled
                          ? '0 3px 10px rgba(220, 38, 38, 0.55)'
                          : 'none',
                      }}
                    >
                      <span className="h-3 w-1.5 rounded-full border border-[#FDE047]/45" />
                    </span>
                    {/* Gold base & red silk tassel */}
                    <span className="h-0.5 w-2 bg-[#F59E0B]" />
                    <span className="h-2 w-0.5 bg-[#DC2626]" />
                  </span>
                )}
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
      className="pointer-events-none absolute inset-x-0 -bottom-5 z-10 overflow-hidden"
    >
      <div className="mx-auto flex max-w-7xl items-start justify-between px-4 sm:px-8">
        {Array.from({ length: 14 }).map((_, i) => {
          const kind = i % 3
          return (
            <span
              key={i}
              className={`flex flex-col items-center ${effectsEnabled ? 'animate-bulb' : ''}`}
              style={{ animationDelay: `${(i % 6) * 0.3}s` }}
            >
              {/* Evergreen holly stem */}
              <span className="h-1.5 w-0.5 bg-[#166534]" />
              {kind === 0 && (
                /* Crimson Christmas bauble */
                <span
                  className="flex h-3.5 w-3.5 items-center justify-center rounded-full border border-[#FDE047]/80 bg-[#DC2626]"
                  style={{
                    boxShadow: effectsEnabled
                      ? '0 2px 10px rgba(220, 38, 38, 0.5)'
                      : 'none',
                  }}
                >
                  <span className="h-1 w-1 rounded-full bg-white/75" />
                </span>
              )}
              {kind === 1 && (
                /* Pine emerald ornament */
                <span
                  className="h-3.5 w-2.5 rounded-full border border-[#DCFCE7] bg-[#166534]"
                  style={{
                    boxShadow: effectsEnabled
                      ? '0 2px 10px rgba(22, 101, 52, 0.45)'
                      : 'none',
                  }}
                />
              )}
              {kind === 2 && (
                /* Golden star drop */
                <span
                  className="text-[12px] leading-none text-[#EAB308]"
                  style={{
                    textShadow: effectsEnabled
                      ? '0 0 8px rgba(250, 204, 21, 0.85)'
                      : 'none',
                  }}
                >
                  ★
                </span>
              )}
            </span>
          )
        })}
      </div>
    </div>
  )
}
