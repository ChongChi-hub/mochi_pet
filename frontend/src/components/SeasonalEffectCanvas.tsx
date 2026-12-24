import { useEffect, useRef } from 'react'
import { useSeasonalTheme } from '../themes/SeasonalContext'

interface Particle {
  x: number
  y: number
  r: number
  vy: number
  vx: number
  phase: number
  alpha: number
  rotation: number
  vr: number
  tint: 'white' | 'mint' | 'gold' | 'apricot' | 'peach'
}

export function SeasonalEffectCanvas({ disabled = false }: { disabled?: boolean }) {
  const { theme, effectsEnabled, reducedMotion } = useSeasonalTheme()
  const canvasRef = useRef<HTMLCanvasElement | null>(null)

  const activeEffect = !disabled && effectsEnabled && !reducedMotion ? theme.effect : 'none'

  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas || activeEffect === 'none') return

    const ctx = canvas.getContext('2d')
    if (!ctx) return

    let animationId = 0
    let width = window.innerWidth
    let height = window.innerHeight
    const dpr = Math.min(window.devicePixelRatio || 1, 2)

    const resize = () => {
      width = window.innerWidth
      height = window.innerHeight
      canvas.width = Math.floor(width * dpr)
      canvas.height = Math.floor(height * dpr)
      canvas.style.width = `${width}px`
      canvas.style.height = `${height}px`
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    }

    resize()
    window.addEventListener('resize', resize)

    const isPetals = activeEffect === 'petals'
    const count = isPetals
      ? Math.min(44, Math.max(20, Math.floor(width / 34)))
      : Math.min(68, Math.max(28, Math.floor(width / 22)))

    const particles: Particle[] = Array.from({ length: count }, (_, idx) => {
      if (isPetals) {
        return {
          x: Math.random() * width,
          y: Math.random() * height,
          r: 4 + Math.random() * 4.5,
          vy: 0.75 + Math.random() * 1.15,
          vx: (Math.random() - 0.35) * 0.65,
          phase: Math.random() * Math.PI * 2,
          alpha: 0.62 + Math.random() * 0.32,
          rotation: Math.random() * Math.PI * 2,
          vr: (Math.random() - 0.5) * 0.035,
          tint: idx % 2 === 0 ? 'apricot' : 'peach',
        }
      }
      return {
        x: Math.random() * width,
        y: Math.random() * height,
        r: 1.8 + Math.random() * 3.4,
        vy: 0.55 + Math.random() * 1.15,
        vx: (Math.random() - 0.5) * 0.35,
        phase: Math.random() * Math.PI * 2,
        alpha: 0.48 + Math.random() * 0.42,
        rotation: 0,
        vr: 0,
        tint: idx % 11 === 0 ? 'gold' : idx % 3 === 0 ? 'mint' : 'white',
      }
    })

    const tick = (now: number) => {
      ctx.clearRect(0, 0, width, height)
      const t = now * 0.001

      for (const p of particles) {
        p.y += p.vy
        p.x += p.vx + Math.sin(t + p.phase) * (isPetals ? 0.55 : 0.35)
        p.rotation += p.vr

        if (p.y > height + 12) {
          p.y = -12
          p.x = Math.random() * width
        }
        if (p.x > width + 12) p.x = -12
        if (p.x < -12) p.x = width + 12

        ctx.save()
        if (isPetals) {
          ctx.translate(p.x, p.y)
          ctx.rotate(p.rotation)
          ctx.beginPath()
          ctx.ellipse(0, 0, p.r, p.r * 0.58, 0, 0, Math.PI * 2)
          ctx.fillStyle =
            p.tint === 'apricot'
              ? `rgba(245, 158, 11, ${p.alpha})`
              : `rgba(244, 63, 94, ${p.alpha * 0.85})`
          ctx.fill()
        } else {
          ctx.beginPath()
          ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2)
          if (p.tint === 'gold') {
            ctx.fillStyle = `rgba(255, 200, 87, ${p.alpha * 0.72})`
          } else if (p.tint === 'mint') {
            ctx.fillStyle = `rgba(14, 124, 123, ${p.alpha * 0.24})`
          } else {
            ctx.fillStyle = `rgba(255, 255, 255, ${p.alpha})`
            ctx.shadowColor = 'rgba(14, 124, 123, 0.24)'
            ctx.shadowBlur = 4
          }
          ctx.fill()
        }
        ctx.restore()
      }

      animationId = requestAnimationFrame(tick)
    }

    animationId = requestAnimationFrame(tick)

    return () => {
      cancelAnimationFrame(animationId)
      window.removeEventListener('resize', resize)
    }
  }, [activeEffect])

  if (activeEffect === 'none') return null

  return (
    <canvas
      ref={canvasRef}
      aria-hidden="true"
      className="pointer-events-none fixed inset-0 z-40"
    />
  )
}
