import { useEffect, useRef } from 'react'
import { useSeasonalTheme } from '../themes/SeasonalContext'

interface Snowflake {
  x: number
  y: number
  r: number
  vy: number
  vx: number
  phase: number
  alpha: number
  tint: 'white' | 'mint' | 'gold'
}

export function SeasonalEffectCanvas({ disabled = false }: { disabled?: boolean }) {
  const { theme, effectsEnabled, reducedMotion } = useSeasonalTheme()
  const canvasRef = useRef<HTMLCanvasElement | null>(null)

  const activeEffect = !disabled && effectsEnabled && !reducedMotion ? theme.effect : 'none'

  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas || activeEffect !== 'snow') return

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

    const count = Math.min(68, Math.max(28, Math.floor(width / 22)))
    const flakes: Snowflake[] = Array.from({ length: count }, (_, idx) => ({
      x: Math.random() * width,
      y: Math.random() * height,
      r: 1.8 + Math.random() * 3.4,
      vy: 0.55 + Math.random() * 1.15,
      vx: (Math.random() - 0.5) * 0.35,
      phase: Math.random() * Math.PI * 2,
      alpha: 0.48 + Math.random() * 0.42,
      tint: idx % 11 === 0 ? 'gold' : idx % 3 === 0 ? 'mint' : 'white',
    }))

    const tick = (now: number) => {
      ctx.clearRect(0, 0, width, height)
      const t = now * 0.001

      for (const f of flakes) {
        f.y += f.vy
        f.x += f.vx + Math.sin(t + f.phase) * 0.35

        if (f.y > height + 8) {
          f.y = -8
          f.x = Math.random() * width
        }
        if (f.x > width + 8) f.x = -8
        if (f.x < -8) f.x = width + 8

        ctx.save()
        ctx.beginPath()
        ctx.arc(f.x, f.y, f.r, 0, Math.PI * 2)
        if (f.tint === 'gold') {
          ctx.fillStyle = `rgba(255, 200, 87, ${f.alpha * 0.72})`
        } else if (f.tint === 'mint') {
          ctx.fillStyle = `rgba(14, 124, 123, ${f.alpha * 0.24})`
        } else {
          ctx.fillStyle = `rgba(255, 255, 255, ${f.alpha})`
          ctx.shadowColor = 'rgba(14, 124, 123, 0.24)'
          ctx.shadowBlur = 4
        }
        ctx.fill()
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
