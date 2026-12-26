import { useEffect, useRef } from 'react'
import { useSeasonalTheme } from '../themes/SeasonalContext'
import type { SeasonalEffectType } from '../themes/types'

type ActiveEffect = Exclude<SeasonalEffectType, 'none'>

type ParticleKind =
  | 'crystal'
  | 'frost'
  | 'mai'
  | 'dao'
  | 'gold-spark'
  | 'blue-spark'
  | 'star-gold'
  | 'confetti-red'
  | 'confetti-gold'
  | 'lotus-petal'
  | 'bamboo-fleck'
  | 'lantern-orb'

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

function createGlowSprite(
  dpr: number,
  innerColor: string,
  midColor: string,
  outerColor: string,
  radius = 6,
): HTMLCanvasElement | null {
  return createSprite(radius * 2 + 4, dpr, (ctx, c) => {
    const grad = ctx.createRadialGradient(c, c, 0, c, c, radius)
    grad.addColorStop(0, innerColor)
    grad.addColorStop(0.55, midColor)
    grad.addColorStop(1, outerColor)
    ctx.fillStyle = grad
    ctx.beginPath()
    ctx.arc(c, c, radius, 0, Math.PI * 2)
    ctx.fill()
  })
}

function createStarSprite(dpr: number, fillColor: string, radius = 8): HTMLCanvasElement | null {
  return createSprite(radius * 2 + 6, dpr, (ctx, c) => {
    ctx.translate(c, c)
    ctx.beginPath()
    for (let i = 0; i < 10; i++) {
      const r = i % 2 === 0 ? radius : radius * 0.42
      const angle = (i * Math.PI) / 5 - Math.PI / 2
      const px = Math.cos(angle) * r
      const py = Math.sin(angle) * r
      if (i === 0) ctx.moveTo(px, py)
      else ctx.lineTo(px, py)
    }
    ctx.closePath()
    ctx.fillStyle = fillColor
    ctx.fill()
  })
}

function createBlossomSprite(
  dpr: number,
  petalColor: string,
  centerColor: string,
): HTMLCanvasElement | null {
  return createSprite(26, dpr, (ctx, c) => {
    const r = 8.5
    ctx.translate(c, c)
    ctx.fillStyle = petalColor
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
    ctx.fillStyle = centerColor
    ctx.fill()
  })
}

function buildSprites(
  activeEffect: ActiveEffect,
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
    const frost = createGlowSprite(
      dpr,
      'rgba(255, 255, 255, 0.95)',
      'rgba(220, 252, 231, 0.55)',
      'rgba(255, 255, 255, 0)',
    )
    if (frost) sprites.frost = frost
    return sprites
  }

  if (activeEffect === 'petals') {
    const mai = createBlossomSprite(dpr, 'rgba(250, 204, 21, 0.95)', 'rgba(180, 83, 9, 0.95)')
    const dao = createBlossomSprite(dpr, 'rgba(251, 113, 133, 0.92)', 'rgba(253, 224, 71, 0.95)')
    const spark = createGlowSprite(
      dpr,
      'rgba(253, 224, 71, 0.95)',
      'rgba(245, 158, 11, 0.55)',
      'rgba(245, 158, 11, 0)',
      5,
    )
    if (mai) sprites.mai = mai
    if (dao) sprites.dao = dao
    if (spark) sprites['gold-spark'] = spark
    return sprites
  }

  if (activeEffect === 'countdown-fireworks') {
    const starGold = createStarSprite(dpr, 'rgba(250, 204, 21, 0.92)', 7)
    const blueSpark = createGlowSprite(
      dpr,
      'rgba(191, 219, 254, 0.95)',
      'rgba(59, 130, 246, 0.6)',
      'rgba(59, 130, 246, 0)',
      5,
    )
    const confettiGold = createSprite(16, dpr, (ctx, c) => {
      ctx.translate(c, c)
      ctx.fillStyle = 'rgba(245, 158, 11, 0.88)'
      ctx.fillRect(-5, -2.2, 10, 4.4)
    })
    if (starGold) sprites['star-gold'] = starGold
    if (blueSpark) sprites['blue-spark'] = blueSpark
    if (confettiGold) sprites['confetti-gold'] = confettiGold
    return sprites
  }

  if (activeEffect === 'gold-embers') {
    const spark = createGlowSprite(
      dpr,
      'rgba(253, 224, 71, 0.95)',
      'rgba(217, 119, 6, 0.55)',
      'rgba(217, 119, 6, 0)',
      5,
    )
    const lotus = createSprite(22, dpr, (ctx, c) => {
      ctx.translate(c, c)
      ctx.fillStyle = 'rgba(245, 158, 11, 0.72)'
      ctx.beginPath()
      ctx.ellipse(0, 0, 4.5, 8, 0, 0, Math.PI * 2)
      ctx.fill()
    })
    if (spark) sprites['gold-spark'] = spark
    if (lotus) sprites['lotus-petal'] = lotus
    return sprites
  }

  if (activeEffect === 'confetti-stars') {
    const starGold = createStarSprite(dpr, 'rgba(250, 204, 21, 0.95)', 7.5)
    const confettiRed = createSprite(16, dpr, (ctx, c) => {
      ctx.translate(c, c)
      ctx.fillStyle = 'rgba(220, 38, 38, 0.85)'
      ctx.fillRect(-5, -2.5, 10, 5)
    })
    const confettiGold = createSprite(16, dpr, (ctx, c) => {
      ctx.translate(c, c)
      ctx.fillStyle = 'rgba(234, 179, 8, 0.88)'
      ctx.fillRect(-4.5, -2, 9, 4)
    })
    if (starGold) sprites['star-gold'] = starGold
    if (confettiRed) sprites['confetti-red'] = confettiRed
    if (confettiGold) sprites['confetti-gold'] = confettiGold
    return sprites
  }

  if (activeEffect === 'lantern-glow') {
    const starGold = createStarSprite(dpr, 'rgba(253, 224, 71, 0.92)', 7)
    const orb = createGlowSprite(
      dpr,
      'rgba(254, 240, 138, 0.95)',
      'rgba(249, 115, 22, 0.6)',
      'rgba(249, 115, 22, 0)',
      6,
    )
    if (starGold) sprites['star-gold'] = starGold
    if (orb) sprites['lantern-orb'] = orb
    return sprites
  }

  // lotus-petals
  const petal = createSprite(22, dpr, (ctx, c) => {
    ctx.translate(c, c)
    ctx.fillStyle = 'rgba(244, 114, 182, 0.82)'
    ctx.beginPath()
    ctx.moveTo(0, -8)
    ctx.quadraticCurveTo(6.5, -1, 0, 8)
    ctx.quadraticCurveTo(-6.5, -1, 0, -8)
    ctx.fill()
  })
  const fleck = createGlowSprite(
    dpr,
    'rgba(253, 224, 71, 0.9)',
    'rgba(20, 184, 166, 0.45)',
    'rgba(20, 184, 166, 0)',
    4.5,
  )
  if (petal) sprites['lotus-petal'] = petal
  if (fleck) sprites['bamboo-fleck'] = fleck
  return sprites
}

function pickKindsForEffect(effect: ActiveEffect): { kinds: ParticleKind[]; count: number; sway: number } {
  switch (effect) {
    case 'snow':
      return { kinds: ['crystal', 'frost', 'frost'], count: 32, sway: 0.35 }
    case 'petals':
      return { kinds: ['mai', 'dao', 'mai', 'dao', 'gold-spark'], count: 24, sway: 0.55 }
    case 'countdown-fireworks':
      return { kinds: ['star-gold', 'blue-spark', 'confetti-gold'], count: 26, sway: 0.45 }
    case 'gold-embers':
      return { kinds: ['gold-spark', 'gold-spark', 'lotus-petal'], count: 20, sway: 0.35 }
    case 'confetti-stars':
      return { kinds: ['star-gold', 'confetti-red', 'confetti-gold'], count: 24, sway: 0.5 }
    case 'lantern-glow':
      return { kinds: ['star-gold', 'lantern-orb', 'lantern-orb'], count: 22, sway: 0.4 }
    case 'lotus-petals':
      return { kinds: ['lotus-petal', 'lotus-petal', 'bamboo-fleck'], count: 22, sway: 0.5 }
  }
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

      const { kinds, count: baseCount, sway } = pickKindsForEffect(activeEffect)
      const count = Math.min(baseCount, Math.max(12, Math.floor(width / 48)))

      const particles: Particle[] = Array.from({ length: count }, (_, idx) => {
        const kind = kinds[idx % kinds.length]
        const isGlow =
          kind === 'frost' ||
          kind === 'gold-spark' ||
          kind === 'blue-spark' ||
          kind === 'lantern-orb' ||
          kind === 'bamboo-fleck'
        return {
          x: Math.random() * width,
          y: Math.random() * height,
          size: isGlow ? 10 + Math.random() * 5 : 15 + Math.random() * 8,
          vy: 0.55 + Math.random() * 0.9,
          vx: (Math.random() - 0.45) * 0.4,
          phase: Math.random() * Math.PI * 2,
          alpha: isGlow ? 0.65 + Math.random() * 0.3 : 0.72 + Math.random() * 0.25,
          rotation: Math.random() * Math.PI * 2,
          vr: isGlow ? 0 : (Math.random() - 0.5) * 0.025,
          kind,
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
            p.x += p.vx + Math.sin(t + p.phase) * sway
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
