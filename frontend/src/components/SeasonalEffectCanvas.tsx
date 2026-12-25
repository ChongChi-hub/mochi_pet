import { useEffect, useRef } from 'react'
import { useSeasonalTheme } from '../themes/SeasonalContext'

type ParticleKind = 'crystal' | 'frost' | 'mai' | 'dao' | 'gold-spark'

interface Particle {
  x: number
  y: number
  size: number
  vy: number
  vx: number
  phase: number
  alpha: number
  rotation: number
  vr: number
  kind: ParticleKind
}

function createSprite(
  logicalSize: number,
  dpr: number,
  draw: (ctx: CanvasRenderingContext2D, center: number) => void,
): HTMLCanvasElement | null {
  const sprite = document.createElement('canvas')
  const pxSize = Math.ceil(logicalSize * dpr)
  sprite.width = pxSize
  sprite.height = pxSize
  const sCtx = sprite.getContext('2d')
  if (!sCtx) return null
  sCtx.setTransform(dpr, 0, 0, dpr, 0, 0)
  draw(sCtx, logicalSize / 2)
  return sprite
}

function buildSprites(
  activeEffect: 'snow' | 'petals',
  dpr: number,
): Partial<Record<ParticleKind, HTMLCanvasElement>> {
  const sprites: Partial<Record<ParticleKind, HTMLCanvasElement>> = {}

  if (activeEffect === 'snow') {
    const crystal = createSprite(28, dpr, (ctx, c) => {
      const r = 9
      ctx.translate(c, c)
      ctx.strokeStyle = 'rgba(255, 255, 255, 0.96)'
      ctx.lineWidth = 1.5
      ctx.lineCap = 'round'
      ctx.shadowColor = 'rgba(22, 101, 52, 0.35)'
      ctx.shadowBlur = 3
      for (let i = 0; i < 6; i++) {
        ctx.save()
        ctx.rotate((i * Math.PI) / 3)
        ctx.beginPath()
        ctx.moveTo(0, 0)
        ctx.lineTo(0, -r)
        ctx.moveTo(0, -r * 0.55)
        ctx.lineTo(-r * 0.25, -r * 0.78)
        ctx.moveTo(0, -r * 0.55)
        ctx.lineTo(r * 0.25, -r * 0.78)
        ctx.stroke()
        ctx.restore()
      }
    })
    if (crystal) sprites.crystal = crystal

    const frost = createSprite(16, dpr, (ctx, c) => {
      const grad = ctx.createRadialGradient(c, c, 0, c, c, 6)
      grad.addColorStop(0, 'rgba(255, 255, 255, 0.95)')
      grad.addColorStop(0.55, 'rgba(220, 252, 231, 0.55)')
      grad.addColorStop(1, 'rgba(255, 255, 255, 0)')
      ctx.fillStyle = grad
      ctx.beginPath()
      ctx.arc(c, c, 6, 0, Math.PI * 2)
      ctx.fill()
    })
    if (frost) sprites.frost = frost
  } else {
    const drawBlossom = (variant: 'mai' | 'dao') =>
      createSprite(26, dpr, (ctx, c) => {
        const r = 8.5
        ctx.translate(c, c)
        ctx.fillStyle =
          variant === 'mai' ? 'rgba(250, 204, 21, 0.95)' : 'rgba(251, 113, 133, 0.92)'
        for (let i = 0; i < 5; i++) {
          const angle = (i * Math.PI * 2) / 5
          ctx.beginPath()
          ctx.ellipse(
            Math.cos(angle) * r * 0.54,
            Math.sin(angle) * r * 0.54,
            r * 0.44,
            r * 0.29,
            angle,
            0,
            Math.PI * 2,
          )
          ctx.fill()
        }
        ctx.beginPath()
        ctx.arc(0, 0, r * 0.22, 0, Math.PI * 2)
        ctx.fillStyle =
          variant === 'mai' ? 'rgba(180, 83, 9, 0.95)' : 'rgba(253, 224, 71, 0.95)'
        ctx.fill()
      })

    const mai = drawBlossom('mai')
    const dao = drawBlossom('dao')
    if (mai) sprites.mai = mai
    if (dao) sprites.dao = dao

    const spark = createSprite(14, dpr, (ctx, c) => {
      const grad = ctx.createRadialGradient(c, c, 0, c, c, 5)
      grad.addColorStop(0, 'rgba(253, 224, 71, 0.95)')
      grad.addColorStop(0.5, 'rgba(245, 158, 11, 0.55)')
      grad.addColorStop(1, 'rgba(245, 158, 11, 0)')
      ctx.fillStyle = grad
      ctx.beginPath()
      ctx.arc(c, c, 5, 0, Math.PI * 2)
      ctx.fill()
    })
    if (spark) sprites['gold-spark'] = spark
  }

  return sprites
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

    let cancelled = false
    let animationId = 0
    let startTimerId = 0
    let idleId: number | null = null
    let lastFrameAt = 0
    let width = window.innerWidth
    let height = window.innerHeight
    const dpr = Math.min(window.devicePixelRatio || 1, 1.5)
    let sprites: Partial<Record<ParticleKind, HTMLCanvasElement>> = {}

    const resize = () => {
      width = window.innerWidth
      height = window.innerHeight
      canvas.width = Math.floor(width * dpr)
      canvas.height = Math.floor(height * dpr)
      canvas.style.width = `${width}px`
      canvas.style.height = `${height}px`
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    }

    const startParticles = () => {
      if (cancelled) return
      sprites = buildSprites(activeEffect, dpr)
      resize()
      window.addEventListener('resize', resize)

    const isPetals = activeEffect === 'petals'
    const count = isPetals
      ? Math.min(26, Math.max(14, Math.floor(width / 52)))
      : Math.min(34, Math.max(18, Math.floor(width / 42)))

    const particles: Particle[] = Array.from({ length: count }, (_, idx) => {
      if (isPetals) {
        const kind: ParticleKind =
          idx % 6 === 0 ? 'gold-spark' : idx % 2 === 0 ? 'mai' : 'dao'
        return {
          x: Math.random() * width,
          y: Math.random() * height,
          size: kind === 'gold-spark' ? 12 : 16 + Math.random() * 8,
          vy: 0.7 + Math.random() * 1.0,
          vx: (Math.random() - 0.35) * 0.6,
          phase: Math.random() * Math.PI * 2,
          alpha: 0.75 + Math.random() * 0.25,
          rotation: Math.random() * Math.PI * 2,
          vr: kind === 'gold-spark' ? 0 : (Math.random() - 0.5) * 0.03,
          kind,
        }
      }
      const isCrystal = idx % 3 === 0
      return {
        x: Math.random() * width,
        y: Math.random() * height,
        size: isCrystal ? 18 + Math.random() * 8 : 8 + Math.random() * 6,
        vy: 0.55 + Math.random() * 0.95,
        vx: (Math.random() - 0.5) * 0.32,
        phase: Math.random() * Math.PI * 2,
        alpha: isCrystal ? 0.78 + Math.random() * 0.2 : 0.6 + Math.random() * 0.35,
        rotation: Math.random() * Math.PI * 2,
        vr: isCrystal ? (Math.random() - 0.5) * 0.018 : 0,
        kind: isCrystal ? 'crystal' : 'frost',
      }
    })

    const tick = (now: number) => {
      if (cancelled) return
      if (!document.hidden && now - lastFrameAt >= 32) {
        lastFrameAt = now
        ctx.clearRect(0, 0, width, height)
        const t = now * 0.001

        for (const p of particles) {
          p.y += p.vy
          p.x += p.vx + Math.sin(t + p.phase) * (isPetals ? 0.55 : 0.35)
          p.rotation += p.vr

          if (p.y > height + 18) {
            p.y = -18
            p.x = Math.random() * width
          }
          if (p.x > width + 18) p.x = -18
          if (p.x < -18) p.x = width + 18

          const sprite = sprites[p.kind]
          if (!sprite) continue

          const half = p.size * 0.5
          ctx.globalAlpha = p.alpha

          if (p.vr === 0) {
            ctx.drawImage(sprite, p.x - half, p.y - half, p.size, p.size)
          } else {
            ctx.save()
            ctx.translate(p.x, p.y)
            ctx.rotate(p.rotation)
            ctx.drawImage(sprite, -half, -half, p.size, p.size)
            ctx.restore()
          }
        }
        ctx.globalAlpha = 1
      }

      animationId = requestAnimationFrame(tick)
    }

      animationId = requestAnimationFrame(tick)
    }

    startTimerId = window.setTimeout(() => {
      const win = window as Window & {
        requestIdleCallback?: (cb: () => void, opts?: { timeout: number }) => number
        cancelIdleCallback?: (id: number) => void
      }
      if (typeof win.requestIdleCallback === 'function') {
        idleId = win.requestIdleCallback(startParticles, { timeout: 1000 })
      } else {
        startParticles()
      }
    }, 2200)

    return () => {
      cancelled = true
      window.clearTimeout(startTimerId)
      if (idleId !== null) {
        const win = window as Window & { cancelIdleCallback?: (id: number) => void }
        win.cancelIdleCallback?.(idleId)
      }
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
