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
  kind: 'crystal' | 'frost' | 'mai' | 'dao' | 'gold-spark'
}

function drawCrystalSnowflake(
  ctx: CanvasRenderingContext2D,
  radius: number,
  alpha: number,
) {
  ctx.strokeStyle = `rgba(255, 255, 255, ${alpha})`
  ctx.lineWidth = Math.max(1, radius * 0.16)
  ctx.lineCap = 'round'
  ctx.shadowColor = 'rgba(22, 101, 52, 0.28)'
  ctx.shadowBlur = 4

  for (let i = 0; i < 6; i++) {
    ctx.save()
    ctx.rotate((i * Math.PI) / 3)
    ctx.beginPath()
    ctx.moveTo(0, 0)
    ctx.lineTo(0, -radius)
    // Side crystal branches
    ctx.moveTo(0, -radius * 0.55)
    ctx.lineTo(-radius * 0.25, -radius * 0.78)
    ctx.moveTo(0, -radius * 0.55)
    ctx.lineTo(radius * 0.25, -radius * 0.78)
    ctx.stroke()
    ctx.restore()
  }
}

function drawFivePetalBlossom(
  ctx: CanvasRenderingContext2D,
  radius: number,
  alpha: number,
  variant: 'mai' | 'dao',
) {
  const petalColor =
    variant === 'mai'
      ? `rgba(250, 204, 21, ${alpha})`
      : `rgba(251, 113, 133, ${alpha})`
  const centerColor =
    variant === 'mai'
      ? `rgba(180, 83, 9, ${alpha})`
      : `rgba(253, 224, 71, ${alpha})`

  ctx.fillStyle = petalColor
  for (let i = 0; i < 5; i++) {
    const angle = (i * Math.PI * 2) / 5
    const px = Math.cos(angle) * radius * 0.55
    const py = Math.sin(angle) * radius * 0.55
    ctx.beginPath()
    ctx.ellipse(px, py, radius * 0.45, radius * 0.3, angle, 0, Math.PI * 2)
    ctx.fill()
  }

  ctx.beginPath()
  ctx.arc(0, 0, radius * 0.22, 0, Math.PI * 2)
  ctx.fillStyle = centerColor
  ctx.fill()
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
      ? Math.min(36, Math.max(18, Math.floor(width / 38)))
      : Math.min(54, Math.max(24, Math.floor(width / 26)))

    const particles: Particle[] = Array.from({ length: count }, (_, idx) => {
      if (isPetals) {
        const kind: Particle['kind'] =
          idx % 7 === 0 ? 'gold-spark' : idx % 2 === 0 ? 'mai' : 'dao'
        return {
          x: Math.random() * width,
          y: Math.random() * height,
          r: kind === 'gold-spark' ? 2.5 + Math.random() * 2 : 5.5 + Math.random() * 4.5,
          vy: 0.7 + Math.random() * 1.1,
          vx: (Math.random() - 0.35) * 0.65,
          phase: Math.random() * Math.PI * 2,
          alpha: 0.72 + Math.random() * 0.25,
          rotation: Math.random() * Math.PI * 2,
          vr: (Math.random() - 0.5) * 0.032,
          kind,
        }
      }
      const isCrystal = idx % 3 === 0
      return {
        x: Math.random() * width,
        y: Math.random() * height,
        r: isCrystal ? 5.5 + Math.random() * 4 : 2 + Math.random() * 2.8,
        vy: 0.55 + Math.random() * 1.05,
        vx: (Math.random() - 0.5) * 0.35,
        phase: Math.random() * Math.PI * 2,
        alpha: isCrystal ? 0.75 + Math.random() * 0.2 : 0.52 + Math.random() * 0.38,
        rotation: Math.random() * Math.PI * 2,
        vr: isCrystal ? (Math.random() - 0.5) * 0.02 : 0,
        kind: isCrystal ? 'crystal' : 'frost',
      }
    })

    const tick = (now: number) => {
      ctx.clearRect(0, 0, width, height)
      const t = now * 0.001

      for (const p of particles) {
        p.y += p.vy
        p.x += p.vx + Math.sin(t + p.phase) * (isPetals ? 0.6 : 0.38)
        p.rotation += p.vr

        if (p.y > height + 14) {
          p.y = -14
          p.x = Math.random() * width
        }
        if (p.x > width + 14) p.x = -14
        if (p.x < -14) p.x = width + 14

        ctx.save()
        ctx.translate(p.x, p.y)
        ctx.rotate(p.rotation)

        if (p.kind === 'mai' || p.kind === 'dao') {
          drawFivePetalBlossom(ctx, p.r, p.alpha, p.kind)
        } else if (p.kind === 'gold-spark') {
          ctx.beginPath()
          ctx.arc(0, 0, p.r, 0, Math.PI * 2)
          ctx.fillStyle = `rgba(245, 158, 11, ${p.alpha})`
          ctx.shadowColor = 'rgba(253, 224, 71, 0.8)'
          ctx.shadowBlur = 6
          ctx.fill()
        } else if (p.kind === 'crystal') {
          drawCrystalSnowflake(ctx, p.r, p.alpha)
        } else {
          ctx.beginPath()
          ctx.arc(0, 0, p.r, 0, Math.PI * 2)
          ctx.fillStyle = `rgba(255, 255, 255, ${p.alpha})`
          ctx.shadowColor = 'rgba(22, 101, 52, 0.22)'
          ctx.shadowBlur = 4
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
