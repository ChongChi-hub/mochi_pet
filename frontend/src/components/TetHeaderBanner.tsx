import { useId } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'
import { ShinyText } from './reactbits'

function LuckyEnvelopeIcon() {
  return (
    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <rect x="4" y="2" width="16" height="20" rx="3" fill="#DC2626" stroke="#991B1B" strokeWidth="1.4" />
      <path d="M4 7.5c4.5 3.5 11.5 3.5 16 0" stroke="#FDE047" strokeWidth="1.5" strokeLinecap="round" />
      <circle cx="12" cy="11.5" r="2.6" fill="#FDE047" />
      <rect x="11.1" y="10.6" width="1.8" height="1.8" fill="#B91C1C" />
    </svg>
  )
}

function RealisticLanternSvg({ size = 34 }: { size?: number }) {
  const uid = useId()
  const silkGrad = `silk-${uid}`
  const brassGrad = `brass-${uid}`

  return (
    <svg
      width={size}
      height={size * 1.65}
      viewBox="0 0 48 80"
      fill="none"
      aria-hidden="true"
      className="tet-candle-glow"
    >
      <defs>
        <radialGradient id={silkGrad} cx="50%" cy="46%" r="55%">
          <stop offset="0%" stopColor="#FEF08A" />
          <stop offset="28%" stopColor="#F97316" />
          <stop offset="68%" stopColor="#DC2626" />
          <stop offset="100%" stopColor="#7F1D1D" />
        </radialGradient>
        <linearGradient id={brassGrad} x1="0%" y1="0%" x2="100%" y2="0%">
          <stop offset="0%" stopColor="#B45309" />
          <stop offset="50%" stopColor="#FDE047" />
          <stop offset="100%" stopColor="#92400E" />
        </linearGradient>
      </defs>

      {/* Hanging silk cord */}
      <line x1="24" y1="0" x2="24" y2="10" stroke="#B45309" strokeWidth="1.8" />
      {/* Top brass cap */}
      <rect x="17" y="9" width="14" height="4" rx="1.5" fill={`url(#${brassGrad})`} />

      {/* 3D Silk lantern body */}
      <ellipse cx="24" cy="28" rx="16" ry="17" fill={`url(#${silkGrad})`} stroke="#991B1B" strokeWidth="1" />
      {/* Curved bamboo ribs */}
      <ellipse cx="24" cy="28" rx="10" ry="17" stroke="#FDE047" strokeOpacity="0.45" strokeWidth="0.9" />
      <ellipse cx="24" cy="28" rx="4.5" ry="17" stroke="#FDE047" strokeOpacity="0.55" strokeWidth="0.9" />
      <path d="M9 24c10 2.2 20 2.2 30 0" stroke="#FDE047" strokeOpacity="0.35" strokeWidth="0.8" />
      <path d="M9 32c10 2.2 20 2.2 30 0" stroke="#FDE047" strokeOpacity="0.35" strokeWidth="0.8" />

      {/* Bottom brass cap */}
      <rect x="18" y="44" width="12" height="3.5" rx="1.2" fill={`url(#${brassGrad})`} />
      {/* Decorative lucky knot */}
      <path d="M24 47.5 28 51.5 24 55.5 20 51.5Z" fill="#DC2626" stroke="#FDE047" strokeWidth="1" />

      {/* Flowing tassel strands */}
      <line x1="21" y1="55.5" x2="20" y2="75" stroke="#DC2626" strokeWidth="1.3" strokeLinecap="round" />
      <line x1="23" y1="55.5" x2="22.5" y2="77" stroke="#F59E0B" strokeWidth="1.2" strokeLinecap="round" />
      <line x1="24" y1="55.5" x2="24" y2="78" stroke="#DC2626" strokeWidth="1.4" strokeLinecap="round" />
      <line x1="25" y1="55.5" x2="25.5" y2="77" stroke="#F59E0B" strokeWidth="1.2" strokeLinecap="round" />
      <line x1="27" y1="55.5" x2="28" y2="75" stroke="#DC2626" strokeWidth="1.3" strokeLinecap="round" />
    </svg>
  )
}

function RealisticBlossomSvg({ variant }: { variant: 'mai' | 'dao' }) {
  const uid = useId()
  const gradId = `petal-${variant}-${uid}`
  const isMai = variant === 'mai'

  return (
    <svg width="26" height="26" viewBox="0 0 40 40" fill="none" aria-hidden="true">
      <defs>
        <radialGradient id={gradId} cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor={isMai ? '#FEF9C3' : '#FFF1F2'} />
          <stop offset="55%" stopColor={isMai ? '#FACC15' : '#FB7185'} />
          <stop offset="100%" stopColor={isMai ? '#CA8A04' : '#E11D48'} />
        </radialGradient>
      </defs>
      {/* Green spring leaves */}
      <path d="M27 24c5-2 9 0 10 4-4 2-8 1-10-4Z" fill="#22C55E" opacity="0.85" />
      <path d="M13 26c-5-1-8 2-9 5 4 2 8 0 9-5Z" fill="#16A34A" opacity="0.85" />

      {/* 5 organic overlapping petals */}
      {[0, 72, 144, 216, 288].map((deg) => (
        <path
          key={deg}
          d="M20 20c-4.5-6-5-12.5 0-14.5 5 2 4.5 8.5 0 14.5Z"
          fill={`url(#${gradId})`}
          stroke={isMai ? '#A16207' : '#BE123C'}
          strokeOpacity="0.35"
          strokeWidth="0.6"
          transform={`rotate(${deg} 20 20)`}
        />
      ))}

      {/* Delicate stamens & pollen */}
      {[0, 45, 90, 135, 180, 225, 270, 315].map((deg) => (
        <g key={deg} transform={`rotate(${deg} 20 20)`}>
          <line x1="20" y1="20" x2="20" y2="13.5" stroke={isMai ? '#9A3412' : '#9F1239'} strokeWidth="0.7" />
          <circle cx="20" cy="13" r="0.9" fill="#FEF08A" />
        </g>
      ))}
      <circle cx="20" cy="20" r="2.6" fill={isMai ? '#B45309' : '#BE123C'} />
    </svg>
  )
}

const GARLAND_ITEMS = [
  { id: 'g1', kind: 'lantern', delay: '0s', size: 32 },
  { id: 'g2', kind: 'mai', delay: '0.5s' },
  { id: 'g3', kind: 'dao', delay: '1.1s' },
  { id: 'g4', kind: 'lantern', delay: '0.3s', size: 28 },
  { id: 'g5', kind: 'mai', delay: '0.9s' },
  { id: 'g6', kind: 'lantern', delay: '0.6s', size: 34 },
  { id: 'g7', kind: 'dao', delay: '1.3s' },
  { id: 'g8', kind: 'mai', delay: '0.4s' },
  { id: 'g9', kind: 'lantern', delay: '0.8s', size: 28 },
  { id: 'g10', kind: 'dao', delay: '0.2s' },
  { id: 'g11', kind: 'lantern', delay: '1.0s', size: 32 },
] as const

const FALLING_PETALS = [
  { id: 'p1', left: '6%', delay: '0s', dur: '8.5s', color: '#FACC15' },
  { id: 'p2', left: '14%', delay: '2.1s', dur: '9.8s', color: '#FB7185' },
  { id: 'p3', left: '24%', delay: '4.3s', dur: '7.9s', color: '#FDE047' },
  { id: 'p4', left: '35%', delay: '1.4s', dur: '10.2s', color: '#F43F5E' },
  { id: 'p5', left: '46%', delay: '3.2s', dur: '8.7s', color: '#FACC15' },
  { id: 'p6', left: '58%', delay: '0.7s', dur: '9.4s', color: '#FB7185' },
  { id: 'p7', left: '69%', delay: '5.0s', dur: '8.3s', color: '#FDE047' },
  { id: 'p8', left: '79%', delay: '2.7s', dur: '10.5s', color: '#F43F5E' },
  { id: 'p9', left: '89%', delay: '1.1s', dur: '9.1s', color: '#FACC15' },
  { id: 'p10', left: '95%', delay: '3.9s', dur: '8.6s', color: '#FB7185' },
] as const

/**
 * Festive Vietnamese Tết top ribbon with lucky red envelope icon.
 */
export function TetTopRibbon() {
  return (
    <div
      className="relative overflow-hidden px-4 py-1.5 text-white"
      style={{
        background: 'linear-gradient(90deg, #7F1D1D 0%, #B91C1C 45%, #B45309 100%)',
      }}
    >
      <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-center gap-x-3 gap-y-1 text-center text-xs">
        <span className="inline-flex items-center gap-1.5 rounded-full bg-[#FDE047] px-2.5 py-0.5 text-[11px] font-extrabold text-[#7F1D1D] shadow-xs">
          <LuckyEnvelopeIcon />
          <span>Tết Sum Vầy 2026</span>
        </span>
        <ShinyText className="font-medium text-[#FFFBEB]">
          Du xuân rạng rỡ cùng bé yêu — Săn bao lì xì ưu đãi &amp; đặt lịch Spa đón Tết
        </ShinyText>
        <Link
          to="/products"
          className="inline-flex items-center gap-1 rounded-full bg-white/15 px-2.5 py-0.5 text-[11px] font-bold text-[#FDE047] ring-1 ring-[#FDE047]/40 transition-colors hover:bg-white/25"
        >
          <span>Săn ưu đãi</span>
          <ArrowRight className="h-3 w-3" />
        </Link>
      </div>
    </div>
  )
}

/**
 * Realistic swaying 3D-shaded silk lanterns and apricot/peach blossoms under the header.
 */
export function TetLanternGarland() {
  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-x-0 top-full z-20 overflow-visible"
    >
      <div className="h-[2px] w-full bg-gradient-to-r from-[#B91C1C]/40 via-[#F59E0B]/75 to-[#B91C1C]/40" />
      <div className="mx-auto flex max-w-7xl items-start justify-between px-4 sm:px-8">
        {GARLAND_ITEMS.map((item, idx) => (
          <div
            key={item.id}
            className={`tet-lantern-sway flex flex-col items-center ${
              idx % 2 === 1 ? 'hidden sm:flex' : 'flex'
            }`}
            style={{ animationDelay: item.delay }}
          >
            {item.kind === 'lantern' ? (
              <RealisticLanternSvg size={item.size} />
            ) : (
              <div className="flex flex-col items-center">
                <span className="h-2.5 w-[1.5px] bg-[#92400E]/70" />
                <RealisticBlossomSvg variant={item.kind} />
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}

/**
 * Gentle 3D tumbling apricot & peach petals drifting across the Hero section.
 */
export function TetFallingPetals() {
  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 z-10 overflow-hidden"
    >
      {FALLING_PETALS.map((p) => (
        <svg
          key={p.id}
          width="14"
          height="14"
          viewBox="0 0 20 20"
          className="tet-petal-drop absolute -top-4"
          style={
            {
              left: p.left,
              animationDelay: p.delay,
              '--petal-dur': p.dur,
            } as React.CSSProperties
          }
        >
          <path
            d="M10 18c-4.5-3-7-7.5-5-11.5C6.5 3.5 10 2 10 2s3.5 1.5 5 4.5C17 10.5 14.5 15 10 18Z"
            fill={p.color}
            fillOpacity="0.88"
          />
        </svg>
      ))}
    </div>
  )
}
