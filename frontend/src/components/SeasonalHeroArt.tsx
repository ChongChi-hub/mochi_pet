import type { SeasonId } from '../themes/types'

/**
 * Renders decorative vector illustrations behind the hero section so each holiday
 * has unmistakable seasonal identity without obscuring clickable elements.
 */
export function SeasonalHeroBackdrop({ seasonId }: { seasonId: SeasonId }) {
  if (seasonId === 'christmas') {
    return (
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 overflow-hidden"
      >
        {/* Top-left evergreen pine branch & snowflakes */}
        <svg
          className="absolute -top-4 -left-4 h-56 w-56 text-[#166534]/15"
          viewBox="0 0 220 220"
          fill="none"
        >
          {/* Pine tree silhouettes */}
          <path d="M55 25 L95 90 H75 L105 140 H15 L45 90 H25 Z" fill="currentColor" />
          <path d="M120 65 L148 112 H133 L156 150 H84 L107 112 H92 Z" fill="currentColor" opacity="0.7" />
          {/* Star & ornament accents */}
          <circle cx="55" cy="20" r="6" fill="#DC2626" opacity="0.45" />
          <circle cx="48" cy="112" r="5" fill="#DC2626" opacity="0.5" />
          <circle cx="72" cy="126" r="5" fill="#EAB308" opacity="0.6" />
          <circle cx="120" cy="60" r="4.5" fill="#EAB308" opacity="0.55" />
        </svg>

        {/* Bottom-right Christmas gifts & pine silhouette */}
        <svg
          className="absolute right-4 -bottom-2 h-52 w-64 text-[#166534]/14"
          viewBox="0 0 260 200"
          fill="none"
        >
          {/* Tall pine */}
          <path d="M195 16 L242 98 H215 L252 162 H138 L175 98 H148 Z" fill="currentColor" />
          <rect x="188" y="162" width="14" height="24" rx="2" fill="#7C2D12" opacity="0.3" />
          {/* Gift boxes */}
          <rect x="74" y="138" width="46" height="40" rx="6" fill="#DC2626" opacity="0.22" />
          <rect x="93" y="138" width="8" height="40" fill="#FDE047" opacity="0.45" />
          <rect x="74" y="154" width="46" height="8" fill="#FDE047" opacity="0.45" />
          <rect x="128" y="152" width="34" height="26" rx="5" fill="#166534" opacity="0.25" />
          <rect x="142" y="152" width="6" height="26" fill="#DC2626" opacity="0.35" />
        </svg>
      </div>
    )
  }

  if (seasonId === 'new_year') {
    return (
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 overflow-hidden"
      >
        {/* Top-left blooming peach/apricot branch (cành đào / mai) */}
        <svg
          className="absolute -top-2 -left-2 h-64 w-72"
          viewBox="0 0 280 240"
          fill="none"
        >
          <path
            d="M-10 36 C 55 48, 95 92, 168 78 C 202 72, 232 54, 255 34"
            stroke="#78350F"
            strokeOpacity="0.24"
            strokeWidth="6"
            strokeLinecap="round"
          />
          <path
            d="M84 68 C 102 104, 128 122, 164 128"
            stroke="#78350F"
            strokeOpacity="0.2"
            strokeWidth="4"
            strokeLinecap="round"
          />
          {/* Yellow Hoa Mai & Pink Hoa Dao blossoms */}
          {[
            { cx: 58, cy: 52, r: 14, color: '#F59E0B' },
            { cx: 122, cy: 84, r: 16, color: '#E11D48' },
            { cx: 174, cy: 76, r: 13, color: '#F59E0B' },
            { cx: 230, cy: 48, r: 12, color: '#E11D48' },
            { cx: 148, cy: 125, r: 12, color: '#F59E0B' },
          ].map((b, idx) => (
            <g key={idx} transform={`translate(${b.cx}, ${b.cy})`} opacity="0.34">
              {[0, 72, 144, 216, 288].map((deg) => (
                <ellipse
                  key={deg}
                  cx="0"
                  cy={-b.r * 0.55}
                  rx={b.r * 0.4}
                  ry={b.r * 0.52}
                  fill={b.color}
                  transform={`rotate(${deg})`}
                />
              ))}
              <circle cx="0" cy="0" r={b.r * 0.25} fill="#FDE047" />
            </g>
          ))}
        </svg>

        {/* Bottom-right golden fireworks & auspicious lanterns */}
        <svg
          className="absolute right-2 top-6 h-56 w-64"
          viewBox="0 0 260 220"
          fill="none"
        >
          {/* Firework burst */}
          <g transform="translate(190, 72)" opacity="0.32">
            {Array.from({ length: 12 }).map((_, i) => (
              <line
                key={i}
                x1="0"
                y1="10"
                x2="0"
                y2="46"
                stroke={i % 2 === 0 ? '#D97706' : '#DC2626'}
                strokeWidth="2.5"
                strokeLinecap="round"
                transform={`rotate(${i * 30})`}
              />
            ))}
            <circle cx="0" cy="0" r="5" fill="#F59E0B" />
          </g>
          {/* Red envelope / gold coin accents */}
          <rect
            x="170"
            y="142"
            width="42"
            height="56"
            rx="7"
            fill="#DC2626"
            opacity="0.16"
            transform="rotate(-8 191 170)"
          />
          <circle cx="192" cy="166" r="9" fill="#F59E0B" opacity="0.26" />
        </svg>
      </div>
    )
  }

  return null
}

/**
 * Corner seasonal emblem placed on the hero photo card.
 */
export function SeasonalPhotoBadge({ seasonId }: { seasonId: SeasonId }) {
  if (seasonId === 'christmas') {
    return (
      <div className="pointer-events-none absolute top-5 left-5 z-10 inline-flex items-center gap-1.5 rounded-full border border-white/80 bg-[#DC2626] px-3 py-1 text-xs font-bold text-white shadow-md">
        <span aria-hidden="true">🎄</span>
        <span>Giáng Sinh An Lành</span>
      </div>
    )
  }

  if (seasonId === 'new_year') {
    return (
      <div className="pointer-events-none absolute top-5 left-5 z-10 inline-flex items-center gap-1.5 rounded-full border border-[#FDE047] bg-[#B91C1C] px-3 py-1 text-xs font-bold text-[#FEF08A] shadow-md">
        <span aria-hidden="true">🧧</span>
        <span>Phát Tài · Đón Xuân</span>
      </div>
    )
  }

  return null
}
