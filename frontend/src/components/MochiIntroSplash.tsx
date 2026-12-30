import { useEffect, useState } from 'react'

const INTRO_SESSION_KEY = 'mochi_intro_seen_v1'

// 14 alternating left/right paw prints walking along a gentle S-curve from bottom-left to top-right.
const PAW_TRAIL: ReadonlyArray<{
  id: number
  left: string
  top: string
  rotate: number
  delayMs: number
}> = [
  { id: 1, left: '14%', top: '88%', rotate: 38, delayMs: 80 },
  { id: 2, left: '21%', top: '85%', rotate: 46, delayMs: 210 },
  { id: 3, left: '23%', top: '76%', rotate: 36, delayMs: 340 },
  { id: 4, left: '31%', top: '73%', rotate: 45, delayMs: 470 },
  { id: 5, left: '34%', top: '64%', rotate: 35, delayMs: 600 },
  { id: 6, left: '42%', top: '61%', rotate: 44, delayMs: 730 },
  { id: 7, left: '46%', top: '52%', rotate: 38, delayMs: 860 },
  { id: 8, left: '54%', top: '48%', rotate: 46, delayMs: 990 },
  { id: 9, left: '57%', top: '39%', rotate: 36, delayMs: 1120 },
  { id: 10, left: '65%', top: '35%', rotate: 45, delayMs: 1250 },
  { id: 11, left: '69%', top: '26%', rotate: 38, delayMs: 1380 },
  { id: 12, left: '77%', top: '22%', rotate: 46, delayMs: 1510 },
  { id: 13, left: '80%', top: '13%', rotate: 36, delayMs: 1640 },
  { id: 14, left: '87%', top: '9%', rotate: 44, delayMs: 1770 },
]

function OutlinePawSvg() {
  return (
    <svg
      width="34"
      height="34"
      viewBox="0 0 40 40"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <ellipse cx="12" cy="14" rx="2.6" ry="3.6" transform="rotate(-14 12 14)" />
      <ellipse cx="17.5" cy="9.5" rx="2.6" ry="3.8" transform="rotate(-4 17.5 9.5)" />
      <ellipse cx="23.5" cy="9.8" rx="2.6" ry="3.8" transform="rotate(6 23.5 9.8)" />
      <ellipse cx="28.5" cy="14.5" rx="2.6" ry="3.5" transform="rotate(16 28.5 14.5)" />
      <path d="M13 24c0-4 3.4-7 7-7s7 3 7 7c0 3.2-2.2 5-4.4 5-1.2 0-1.9-.6-2.6-.6s-1.4.6-2.6.6C15.2 29 13 27.2 13 24Z" />
    </svg>
  )
}

/**
 * Full-screen pre-homepage splash inspired by the user's reference video:
 * color-shifting backdrop, diagonal paw-print walk, and centered mochi logo.
 */
export function MochiIntroSplash() {
  const [phase, setPhase] = useState<'visible' | 'fading' | 'done'>(() => {
    if (typeof window === 'undefined') return 'done'
    if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return 'done'
    try {
      if (window.sessionStorage.getItem(INTRO_SESSION_KEY) === '1') {
        return 'done'
      }
    } catch {
      // Ignore storage errors
    }
    return 'visible'
  })

  const dismissIntro = () => {
    try {
      window.sessionStorage.setItem(INTRO_SESSION_KEY, '1')
    } catch {
      // Ignore storage errors
    }
    setPhase('fading')
    window.setTimeout(() => setPhase('done'), 420)
  }

  useEffect(() => {
    if (phase !== 'visible') return
    const fadeTimer = window.setTimeout(() => {
      try {
        window.sessionStorage.setItem(INTRO_SESSION_KEY, '1')
      } catch {
        // Ignore storage errors
      }
      setPhase('fading')
    }, 2400)
    const doneTimer = window.setTimeout(() => {
      setPhase('done')
    }, 2850)

    return () => {
      window.clearTimeout(fadeTimer)
      window.clearTimeout(doneTimer)
    }
  }, [phase])

  if (phase === 'done') {
    return null
  }

  return (
    <div
      role="status"
      aria-label="Đang mở cửa hàng Mochi Pet"
      onClick={dismissIntro}
      className={`mochi-intro-bg fixed inset-0 z-[100] flex cursor-pointer items-center justify-center overflow-hidden transition-opacity duration-400 ${
        phase === 'fading' ? 'pointer-events-none opacity-0' : 'opacity-100'
      }`}
    >
      {/* Diagonal walking paw prints */}
      <div aria-hidden="true" className="pointer-events-none absolute inset-0 text-[#4A1C24]">
        {PAW_TRAIL.map((paw) => (
          <span
            key={paw.id}
            className="mochi-paw-step absolute -translate-x-1/2 -translate-y-1/2"
            style={{
              left: paw.left,
              top: paw.top,
              animationDelay: `${paw.delayMs}ms`,
            }}
          >
            <span className="block" style={{ transform: `rotate(${paw.rotate}deg)` }}>
              <OutlinePawSvg />
            </span>
          </span>
        ))}
      </div>

      {/* Centered Mochi logo & subtitle */}
      <div className="relative z-10 flex flex-col items-center px-6 text-center">
        <div className="rounded-3xl bg-white/92 px-7 py-4 shadow-2xl shadow-black/10 ring-1 ring-white/80 backdrop-blur-sm">
          <picture className="block h-14 sm:h-16">
            <source srcSet="/logo-wordmark.webp" type="image/webp" />
            <img
              src="/logo-wordmark.png"
              alt="Mochi Pet"
              width={204}
              height={64}
              className="h-full w-auto object-contain"
            />
          </picture>
        </div>
        <p className="mt-4 text-sm font-semibold tracking-wide text-white drop-shadow-xs sm:text-base">
          Cửa hàng &amp; Spa Thú Cưng
        </p>
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation()
            dismissIntro()
          }}
          className="mt-5 rounded-full bg-white/20 px-4 py-1.5 text-xs font-semibold text-white ring-1 ring-white/45 backdrop-blur-xs transition-colors hover:bg-white/30"
        >
          Vào trang chủ ngay →
        </button>
      </div>
    </div>
  )
}
