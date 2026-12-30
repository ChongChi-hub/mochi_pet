import { Link } from 'react-router-dom'
import { ArrowRight, Sparkles } from 'lucide-react'
import { ShinyText } from './reactbits'

const LANTERN_POSITIONS = [
  { id: 'l1', type: 'lantern', delay: '0s', size: 'md' },
  { id: 'b1', type: 'mai', delay: '0.4s', size: 'sm' },
  { id: 'l2', type: 'charm', delay: '0.8s', size: 'sm' },
  { id: 'b2', type: 'dao', delay: '1.1s', size: 'sm' },
  { id: 'l3', type: 'lantern', delay: '0.3s', size: 'md' },
  { id: 'b3', type: 'mai', delay: '0.9s', size: 'sm' },
  { id: 'l4', type: 'lantern', delay: '0.6s', size: 'md' },
  { id: 'b4', type: 'dao', delay: '1.3s', size: 'sm' },
  { id: 'l5', type: 'charm', delay: '0.2s', size: 'sm' },
  { id: 'b5', type: 'mai', delay: '0.7s', size: 'sm' },
  { id: 'l6', type: 'lantern', delay: '1.0s', size: 'md' },
] as const

/**
 * Festive Vietnamese Tết top ribbon with swaying red silk lanterns and mai/đào blossoms.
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
        <span className="inline-flex items-center gap-1 rounded-full bg-[#FDE047] px-2.5 py-0.5 text-[11px] font-extrabold text-[#7F1D1D] shadow-xs">
          <Sparkles className="h-3 w-3" />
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
 * Swaying red lanterns & apricot/peach blossom garland along the bottom edge of the header.
 */
export function TetLanternGarland() {
  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-x-0 top-full z-20 overflow-hidden"
    >
      <div className="h-[2px] w-full bg-gradient-to-r from-[#B91C1C]/35 via-[#F59E0B]/70 to-[#B91C1C]/35" />
      <div className="mx-auto flex max-w-7xl items-start justify-between px-4 sm:px-8">
        {LANTERN_POSITIONS.map((item, idx) => (
          <div
            key={item.id}
            className={`tet-lantern-sway flex flex-col items-center ${
              idx % 2 === 1 ? 'hidden sm:flex' : 'flex'
            }`}
            style={{ animationDelay: item.delay }}
          >
            <span className="h-2 w-0.5 bg-[#B45309]" />
            {item.type === 'lantern' && (
              <div className="flex flex-col items-center">
                <span className="h-1 w-3 rounded-t-sm bg-[#F59E0B]" />
                <span className="flex h-5 w-4 items-center justify-center rounded-full border border-[#FDE047]/80 bg-gradient-to-b from-[#EF4444] to-[#991B1B] shadow-md shadow-red-600/35">
                  <span className="h-3.5 w-1.5 rounded-full border border-[#FDE047]/55" />
                </span>
                <span className="h-0.5 w-2.5 bg-[#F59E0B]" />
                <span className="h-2.5 w-0.5 bg-[#DC2626]" />
              </div>
            )}
            {item.type === 'charm' && (
              <div className="flex flex-col items-center">
                <span className="flex h-4 w-4 rotate-45 items-center justify-center rounded-[2px] border border-[#FDE047] bg-[#B91C1C] shadow-xs">
                  <span className="h-1.5 w-1.5 rounded-xs bg-[#FDE047]" />
                </span>
                <span className="mt-0.5 h-2 w-0.5 bg-[#D97706]" />
              </div>
            )}
            {item.type === 'mai' && (
              <svg width="16" height="16" viewBox="0 0 24 24" fill="#FACC15">
                <circle cx="12" cy="5.5" r="3.5" />
                <circle cx="18" cy="10" r="3.5" />
                <circle cx="15.8" cy="17" r="3.5" />
                <circle cx="8.2" cy="17" r="3.5" />
                <circle cx="6" cy="10" r="3.5" />
                <circle cx="12" cy="12" r="2.2" fill="#B91C1C" />
              </svg>
            )}
            {item.type === 'dao' && (
              <svg width="16" height="16" viewBox="0 0 24 24" fill="#FB7185">
                <circle cx="12" cy="5.5" r="3.5" />
                <circle cx="18" cy="10" r="3.5" />
                <circle cx="15.8" cy="17" r="3.5" />
                <circle cx="8.2" cy="17" r="3.5" />
                <circle cx="6" cy="10" r="3.5" />
                <circle cx="12" cy="12" r="2.2" fill="#FEF08A" />
              </svg>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}
