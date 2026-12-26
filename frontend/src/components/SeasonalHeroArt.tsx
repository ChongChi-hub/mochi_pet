import type { SeasonId } from '../themes/types'

/**
 * Renders decorative vector illustrations behind the hero section so each holiday
 * has unmistakable cultural & seasonal identity without obscuring clickable elements.
 */
export function SeasonalHeroBackdrop({ seasonId }: { seasonId: SeasonId }) {
  if (seasonId === 'christmas') {
    return (
      <div key="christmas" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        <svg
          className="absolute -top-4 -left-4 h-56 w-56 text-[#166534]/15"
          viewBox="0 0 220 220"
          fill="none"
        >
          <path d="M55 25 L95 90 H75 L105 140 H15 L45 90 H25 Z" fill="currentColor" />
          <path
            d="M120 65 L148 112 H133 L156 150 H84 L107 112 H92 Z"
            fill="currentColor"
            opacity="0.7"
          />
          <circle cx="55" cy="20" r="6" fill="#B91C1C" opacity="0.45" />
          <circle cx="48" cy="112" r="5" fill="#B91C1C" opacity="0.5" />
          <circle cx="72" cy="126" r="5" fill="#EAB308" opacity="0.6" />
          <circle cx="120" cy="60" r="4.5" fill="#EAB308" opacity="0.55" />
        </svg>

        <svg
          className="absolute right-4 -bottom-2 h-52 w-64 text-[#166534]/14"
          viewBox="0 0 260 200"
          fill="none"
        >
          <path d="M195 16 L242 98 H215 L252 162 H138 L175 98 H148 Z" fill="currentColor" />
          <rect x="188" y="162" width="14" height="24" rx="2" fill="#7C2D12" opacity="0.3" />
          <rect x="74" y="138" width="46" height="40" rx="6" fill="#B91C1C" opacity="0.22" />
          <rect x="93" y="138" width="8" height="40" fill="#FDE047" opacity="0.45" />
          <rect x="74" y="154" width="46" height="8" fill="#FDE047" opacity="0.45" />
          <rect x="128" y="152" width="34" height="26" rx="5" fill="#166534" opacity="0.25" />
          <rect x="142" y="152" width="6" height="26" fill="#B91C1C" opacity="0.35" />
        </svg>
      </div>
    )
  }

  if (seasonId === 'new_year') {
    return (
      <div key="new_year" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        {/* Midnight countdown clock silhouette */}
        <svg className="absolute -top-6 -left-6 h-56 w-56 opacity-20" viewBox="0 0 200 200" fill="none">
          <circle cx="96" cy="96" r="66" stroke="#1D4ED8" strokeWidth="5" />
          <circle cx="96" cy="96" r="54" stroke="#B45309" strokeWidth="2" strokeDasharray="6 6" />
          <line x1="96" y1="96" x2="96" y2="54" stroke="#1D4ED8" strokeWidth="4" strokeLinecap="round" />
          <line x1="96" y1="96" x2="124" y2="80" stroke="#B45309" strokeWidth="3" strokeLinecap="round" />
          <circle cx="96" cy="96" r="5" fill="#1D4ED8" />
        </svg>
        {/* Champagne gold & royal blue fireworks */}
        <svg className="absolute right-4 top-6 h-56 w-64 opacity-28" viewBox="0 0 260 220" fill="none">
          <g transform="translate(185, 82)">
            {Array.from({ length: 14 }).map((_, i) => (
              <line
                key={i}
                x1="0"
                y1="10"
                x2="0"
                y2={i % 2 === 0 ? '48' : '34'}
                stroke={i % 2 === 0 ? '#B45309' : '#1D4ED8'}
                strokeWidth="2.5"
                strokeLinecap="round"
                transform={`rotate(${(i * 360) / 14})`}
              />
            ))}
            <circle cx="0" cy="0" r="6" fill="#FDE047" />
          </g>
        </svg>
      </div>
    )
  }

  if (seasonId === 'tet_nguyen_dan') {
    return (
      <div key="tet_nguyen_dan" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        <svg className="absolute -top-2 -left-2 h-64 w-72" viewBox="0 0 280 240" fill="none">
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

        <svg className="absolute right-2 top-6 h-56 w-64" viewBox="0 0 260 220" fill="none">
          <g transform="translate(190, 72)" opacity="0.32">
            {Array.from({ length: 12 }).map((_, i) => (
              <line
                key={i}
                x1="0"
                y1="10"
                x2="0"
                y2="46"
                stroke={i % 2 === 0 ? '#D97706' : '#B91C1C'}
                strokeWidth="2.5"
                strokeLinecap="round"
                transform={`rotate(${i * 30})`}
              />
            ))}
            <circle cx="0" cy="0" r="5" fill="#F59E0B" />
          </g>
          <rect
            x="170"
            y="142"
            width="42"
            height="56"
            rx="7"
            fill="#B91C1C"
            opacity="0.16"
            transform="rotate(-8 191 170)"
          />
          <circle cx="192" cy="166" r="9" fill="#F59E0B" opacity="0.26" />
        </svg>
      </div>
    )
  }

  if (seasonId === 'hung_kings') {
    return (
      <div key="hung_kings" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        {/* Dong Son Bronze Drum motif */}
        <svg className="absolute -top-8 -left-8 h-72 w-72 opacity-18" viewBox="0 0 240 240" fill="none">
          <circle cx="120" cy="120" r="96" stroke="#92400E" strokeWidth="3" />
          <circle cx="120" cy="120" r="76" stroke="#991B1B" strokeWidth="2" strokeDasharray="5 5" />
          <circle cx="120" cy="120" r="54" stroke="#92400E" strokeWidth="2.5" />
          <circle cx="120" cy="120" r="24" fill="#92400E" fillOpacity="0.22" />
          {Array.from({ length: 12 }).map((_, i) => (
            <polygon
              key={i}
              points="120,66 125,92 115,92"
              fill="#991B1B"
              opacity="0.65"
              transform={`rotate(${i * 30} 120 120)`}
            />
          ))}
        </svg>
        {/* Nghia Linh mountain & curved temple roof silhouette */}
        <svg className="absolute right-0 -bottom-2 h-52 w-72 opacity-18" viewBox="0 0 280 200" fill="none">
          <path d="M10 190 L95 95 L165 155 L220 105 L280 190 Z" fill="#92400E" opacity="0.35" />
          <path
            d="M110 120 Q175 95 240 120 L225 134 H125 Z"
            fill="#991B1B"
            opacity="0.55"
          />
          <rect x="142" y="134" width="66" height="44" rx="2" fill="#991B1B" opacity="0.35" />
        </svg>
      </div>
    )
  }

  if (seasonId === 'national_day') {
    return (
      <div key="national_day" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        {/* Flowing silk ribbon & golden star */}
        <svg className="absolute -top-2 -left-4 h-64 w-72 opacity-22" viewBox="0 0 260 220" fill="none">
          <path
            d="M-10 70 C 50 30, 120 110, 210 45"
            stroke="#B91C1C"
            strokeWidth="16"
            strokeLinecap="round"
            opacity="0.45"
          />
          <polygon
            points="92,26 101,54 130,54 106,71 115,98 92,81 69,98 78,71 54,54 83,54"
            fill="#A16207"
            opacity="0.7"
          />
        </svg>
        {/* Celebration fireworks */}
        <svg className="absolute right-2 top-6 h-56 w-64 opacity-24" viewBox="0 0 260 220" fill="none">
          <g transform="translate(185, 85)">
            {Array.from({ length: 12 }).map((_, i) => (
              <line
                key={i}
                x1="0"
                y1="10"
                x2="0"
                y2="48"
                stroke={i % 2 === 0 ? '#B91C1C' : '#A16207'}
                strokeWidth="3"
                strokeLinecap="round"
                transform={`rotate(${i * 30})`}
              />
            ))}
            <circle cx="0" cy="0" r="6" fill="#FACC15" />
          </g>
        </svg>
      </div>
    )
  }

  if (seasonId === 'mid_autumn') {
    return (
      <div key="mid_autumn" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        {/* Star lantern top-left */}
        <svg className="absolute -top-2 left-2 h-56 w-56 opacity-20" viewBox="0 0 200 200" fill="none">
          <circle cx="96" cy="96" r="56" stroke="#C2410C" strokeWidth="3" />
          <polygon
            points="96,42 110,82 152,82 118,106 130,146 96,122 62,146 74,106 40,82 82,82"
            fill="#F59E0B"
            stroke="#4338CA"
            strokeWidth="2.5"
          />
        </svg>
        {/* Full moon & dreamy clouds top-right */}
        <svg className="absolute right-4 top-4 h-60 w-64 opacity-26" viewBox="0 0 240 220" fill="none">
          <circle cx="165" cy="76" r="44" fill="#FDE047" />
          <circle cx="165" cy="76" r="58" stroke="#4338CA" strokeWidth="2" strokeDasharray="6 6" />
          <path
            d="M72 130 Q92 112 118 122 Q138 110 162 126 Q178 134 168 146 H78 Q60 144 72 130 Z"
            fill="#4338CA"
            opacity="0.35"
          />
        </svg>
      </div>
    )
  }

  if (seasonId === 'vietnam_culture') {
    return (
      <div key="vietnam_culture" aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        {/* Conical hat & bamboo stalks */}
        <svg className="absolute -top-2 left-2 h-60 w-64 opacity-22" viewBox="0 0 240 220" fill="none">
          <path d="M26 190 L32 30 M54 190 L48 45" stroke="#0E635D" strokeWidth="4" strokeLinecap="round" />
          <polygon points="128,44 190,104 66,104" fill="#FCD34D" opacity="0.55" stroke="#0E635D" strokeWidth="2.5" />
          <path d="M66 104 Q128 116 190 104" stroke="#0E635D" strokeWidth="2.5" />
        </svg>
        {/* Lotus blossom on traditional wave */}
        <svg className="absolute right-2 -bottom-2 h-56 w-64 opacity-24" viewBox="0 0 240 210" fill="none">
          <g transform="translate(160, 128)">
            <ellipse cx="0" cy="-28" rx="14" ry="32" fill="#BE185D" opacity="0.7" />
            <ellipse cx="-20" cy="-16" rx="12" ry="28" fill="#BE185D" opacity="0.55" transform="rotate(-28 -20 -16)" />
            <ellipse cx="20" cy="-16" rx="12" ry="28" fill="#BE185D" opacity="0.55" transform="rotate(28 20 -16)" />
            <ellipse cx="-34" cy="-4" rx="10" ry="22" fill="#0E635D" opacity="0.45" transform="rotate(-50 -34 -4)" />
            <ellipse cx="34" cy="-4" rx="10" ry="22" fill="#0E635D" opacity="0.45" transform="rotate(50 34 -4)" />
          </g>
          <path
            d="M40 176 Q75 162 110 176 T180 176 T235 176"
            stroke="#0E635D"
            strokeWidth="3"
            fill="none"
          />
        </svg>
      </div>
    )
  }

  return null
}

const PHOTO_BADGES: Record<
  Exclude<SeasonId, 'default'>,
  { icon: string; label: string; className: string }
> = {
  christmas: {
    icon: '🎄',
    label: 'Giáng Sinh An Lành',
    className: 'border-white/80 bg-[#B91C1C] text-white',
  },
  new_year: {
    icon: '🎆',
    label: 'Chúc Mừng Năm Mới 1/1',
    className: 'border-[#FDE047] bg-[#1D4ED8] text-white',
  },
  tet_nguyen_dan: {
    icon: '🧧',
    label: 'Phát Tài · Đón Xuân',
    className: 'border-[#FDE047] bg-[#B91C1C] text-[#FEF08A]',
  },
  hung_kings: {
    icon: '🥁',
    label: 'Hướng Về Nguồn Cội · 10/3 ÂL',
    className: 'border-[#FCD34D] bg-[#991B1B] text-[#FEF3C7]',
  },
  national_day: {
    icon: '🇻🇳',
    label: 'Mừng Quốc Khánh 2/9',
    className: 'border-[#FACC15] bg-[#B91C1C] text-[#FEF08A]',
  },
  mid_autumn: {
    icon: '🏮',
    label: 'Đêm Hội Trăng Rằm & Bé Yêu',
    className: 'border-[#FDE047] bg-[#4338CA] text-white',
  },
  vietnam_culture: {
    icon: '🪷',
    label: 'Tôn Vinh Văn Hóa Việt',
    className: 'border-[#FCD34D] bg-[#0E635D] text-white',
  },
}

/**
 * Corner seasonal emblem placed on the hero photo card.
 */
export function SeasonalPhotoBadge({ seasonId }: { seasonId: SeasonId }) {
  if (seasonId === 'default') return null
  const badge = PHOTO_BADGES[seasonId]
  return (
    <div
      className={`pointer-events-none absolute top-5 left-5 z-10 inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-bold shadow-md ${badge.className}`}
    >
      <span aria-hidden="true">{badge.icon}</span>
      <span>{badge.label}</span>
    </div>
  )
}
