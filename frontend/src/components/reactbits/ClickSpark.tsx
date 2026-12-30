import { useCallback, useEffect, useRef, type MouseEvent, type ReactNode } from 'react'

interface FireworkParticle {
  x: number
  y: number
  vx: number
  vy: number
  alpha: number
  decay: number
  size: number
  color: string
  trail: Array<{ x: number; y: number }>
}

interface FlashRing {
  x: number
  y: number
  radius: number
  maxRadius: number
  alpha: number
  color: string
}

interface ClickSparkProps {
  children: ReactNode
  sparkColor?: string
  className?: string
}

const FIREWORK_PALETTE = [
  '#FDE047',
  '#FACC15',
  '#F59E0B',
  '#EF4444',
  '#FB7185',
  '#FFFBEB',
]

/**
 * Realistic physics-based canvas firework burst on click:
 * radial velocity, air drag, gravity arc, glowing trails, and central flash ring.
 */
export function ClickSpark({
  children,
  sparkColor,
  className = '',
}: ClickSparkProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null)
  const particlesRef = useRef<FireworkParticle[]>([])
  const ringsRef = useRef<FlashRing[]>([])
  const rafRef = useRef<number | null>(null)

  const syncCanvasSize = useCallback(() => {
    const canvas = canvasRef.current
    if (!canvas || typeof window === 'undefined') return
    const dpr = Math.min(window.devicePixelRatio || 1, 2)
    const width = window.innerWidth
    const height = window.innerHeight
    if (canvas.width !== width * dpr || canvas.height !== height * dpr) {
      canvas.width = width * dpr
      canvas.height = height * dpr
      canvas.style.width = `${width}px`
      canvas.style.height = `${height}px`
    }
  }, [])

  useEffect(() => {
    syncCanvasSize()
    window.addEventListener('resize', syncCanvasSize, { passive: true })
    return () => {
      window.removeEventListener('resize', syncCanvasSize)
      if (rafRef.current !== null) {
        window.cancelAnimationFrame(rafRef.current)
      }
    }
  }, [syncCanvasSize])

  const startLoop = useCallback(() => {
    if (rafRef.current !== null) return

    const tick = () => {
      const canvas = canvasRef.current
      const ctx = canvas?.getContext('2d')
      if (!canvas || !ctx) {
        rafRef.current = null
        return
      }

      const dpr = Math.min(window.devicePixelRatio || 1, 2)
      ctx.save()
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
      ctx.clearRect(0, 0, window.innerWidth, window.innerHeight)

      // Draw expanding flash rings
      const nextRings: FlashRing[] = []
      for (const ring of ringsRef.current) {
        ring.radius += (ring.maxRadius - ring.radius) * 0.24
        ring.alpha *= 0.82
        if (ring.alpha > 0.03) {
          ctx.beginPath()
          ctx.arc(ring.x, ring.y, ring.radius, 0, Math.PI * 2)
          ctx.strokeStyle = ring.color
          ctx.globalAlpha = ring.alpha
          ctx.lineWidth = 1.8
          ctx.stroke()
          nextRings.push(ring)
        }
      }
      ringsRef.current = nextRings

      // Draw firework particles with trails and gravity
      const nextParticles: FireworkParticle[] = []
      for (const p of particlesRef.current) {
        p.trail.push({ x: p.x, y: p.y })
        if (p.trail.length > 5) p.trail.shift()

        p.vx *= 0.945
        p.vy = p.vy * 0.945 + 0.13 // air drag + gravity arc
        p.x += p.vx
        p.y += p.vy
        p.alpha -= p.decay

        if (p.alpha > 0.02) {
          // Glowing tail
          if (p.trail.length > 1) {
            ctx.beginPath()
            ctx.moveTo(p.trail[0].x, p.trail[0].y)
            for (let i = 1; i < p.trail.length; i++) {
              ctx.lineTo(p.trail[i].x, p.trail[i].y)
            }
            ctx.lineTo(p.x, p.y)
            ctx.strokeStyle = p.color
            ctx.globalAlpha = p.alpha * 0.65
            ctx.lineWidth = p.size
            ctx.lineCap = 'round'
            ctx.stroke()
          }

          // Bright glowing head
          ctx.beginPath()
          ctx.arc(p.x, p.y, p.size * 0.9, 0, Math.PI * 2)
          ctx.fillStyle = '#FFFFFF'
          ctx.shadowColor = p.color
          ctx.shadowBlur = 10
          ctx.globalAlpha = p.alpha
          ctx.fill()
          ctx.shadowBlur = 0

          nextParticles.push(p)
        }
      }
      particlesRef.current = nextParticles
      ctx.restore()

      if (particlesRef.current.length > 0 || ringsRef.current.length > 0) {
        rafRef.current = window.requestAnimationFrame(tick)
      } else {
        rafRef.current = null
      }
    }

    rafRef.current = window.requestAnimationFrame(tick)
  }, [])

  const handleClick = useCallback(
    (e: MouseEvent<HTMLDivElement>) => {
      if (typeof window === 'undefined') return
      if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return

      syncCanvasSize()
      const x = e.clientX
      const y = e.clientY
      const count = 26

      ringsRef.current.push({
        x,
        y,
        radius: 2,
        maxRadius: 34,
        alpha: 0.75,
        color: '#FACC15',
      })

      for (let i = 0; i < count; i++) {
        const baseAngle = (Math.PI * 2 * i) / count
        const angle = baseAngle + (Math.random() - 0.5) * 0.28
        const speed = 2.2 + Math.random() * 4.6
        const color =
          sparkColor && !sparkColor.startsWith('var(') && i % 4 === 0
            ? sparkColor
            : FIREWORK_PALETTE[Math.floor(Math.random() * FIREWORK_PALETTE.length)]

        particlesRef.current.push({
          x,
          y,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed - 0.8,
          alpha: 1,
          decay: 0.017 + Math.random() * 0.014,
          size: 1.5 + Math.random() * 1.6,
          color,
          trail: [],
        })
      }

      // Cap total concurrent particles to keep 60fps smooth
      if (particlesRef.current.length > 160) {
        particlesRef.current = particlesRef.current.slice(-160)
      }

      startLoop()
    },
    [sparkColor, startLoop, syncCanvasSize],
  )

  return (
    <div onClick={handleClick} className={`relative ${className}`}>
      {children}
      <canvas
        ref={canvasRef}
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 z-50"
      />
    </div>
  )
}
