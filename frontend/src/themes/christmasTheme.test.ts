import { describe, expect, it } from 'vitest'
import {
  DEFAULT_ACTIVE_SEASON,
  SEASON_LIST,
  SEASON_REGISTRY,
  resolveSeasonTheme,
} from './registry'
import { christmasTheme } from './seasons/christmas'
import { defaultTheme } from './seasons/defaultTheme'
import { hungKingsTheme } from './seasons/hungKings'
import { midAutumnTheme } from './seasons/midAutumn'
import { nationalDayTheme } from './seasons/nationalDay'
import { newYearTheme } from './seasons/newYear'
import { tetNguyenDanTheme } from './seasons/tetNguyenDan'
import { vietnamCultureTheme } from './seasons/vietnamCulture'

function hexToRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '')
  const num = parseInt(clean, 16)
  return [(num >> 16) & 255, (num >> 8) & 255, num & 255]
}

function relativeLuminance(hex: string): number {
  const [r, g, b] = hexToRgb(hex).map((channel) => {
    const s = channel / 255
    return s <= 0.03928 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function contrastRatio(hexA: string, hexB: string): number {
  const l1 = relativeLuminance(hexA)
  const l2 = relativeLuminance(hexB)
  const lighter = Math.max(l1, l2)
  const darker = Math.min(l1, l2)
  return (lighter + 0.05) / (darker + 0.05)
}

describe('Storefront seasonal theme registry & WCAG AA contrast', () => {
  it('registers all 8 themes with distinct holiday identities, motifs, and palettes', () => {
    expect(DEFAULT_ACTIVE_SEASON).toBe('christmas')
    expect(SEASON_LIST).toHaveLength(8)
    expect(Object.keys(SEASON_REGISTRY)).toEqual([
      'default',
      'new_year',
      'tet_nguyen_dan',
      'christmas',
      'hung_kings',
      'national_day',
      'mid_autumn',
      'vietnam_culture',
    ])

    expect(defaultTheme.effect).toBe('none')
    expect(newYearTheme.effect).toBe('countdown-fireworks')
    expect(tetNguyenDanTheme.effect).toBe('petals')
    expect(christmasTheme.effect).toBe('snow')
    expect(hungKingsTheme.effect).toBe('gold-embers')
    expect(nationalDayTheme.effect).toBe('confetti-stars')
    expect(midAutumnTheme.effect).toBe('lantern-glow')
    expect(vietnamCultureTheme.effect).toBe('lotus-petals')
  })

  it('resolves every valid id and falls back safely for unknown or empty ids', () => {
    for (const theme of SEASON_LIST) {
      expect(resolveSeasonTheme(theme.id)).toBe(theme)
    }
    expect(resolveSeasonTheme('unknown')).toBe(christmasTheme)
    expect(resolveSeasonTheme(null)).toBe(christmasTheme)
  })

  it('satisfies WCAG AA (>= 4.5:1) color contrast across every token pair in all 8 themes', () => {
    for (const theme of SEASON_LIST) {
      const t = theme.tokens
      expect(contrastRatio('#FFFFFF', t.primary), `${theme.id} white/primary`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio('#FFFFFF', t.primaryHover), `${theme.id} white/primaryHover`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio('#FFFFFF', t.accent), `${theme.id} white/accent`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio('#FFFFFF', t.accentHover), `${theme.id} white/accentHover`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio('#FFFFFF', t.darkSurface), `${theme.id} white/darkSurface`).toBeGreaterThanOrEqual(4.5)

      expect(contrastRatio(t.primary, '#FFFFFF'), `${theme.id} primary/white`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.primary, t.heroBg), `${theme.id} primary/heroBg`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.primary, t.surface), `${theme.id} primary/surface`).toBeGreaterThanOrEqual(4.5)

      expect(contrastRatio(t.ink, '#FFFFFF'), `${theme.id} ink/white`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.ink, t.heroBg), `${theme.id} ink/heroBg`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.ink, t.badge), `${theme.id} ink/badge`).toBeGreaterThanOrEqual(4.5)

      expect(contrastRatio(t.inkMuted, '#FFFFFF'), `${theme.id} inkMuted/white`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.inkMuted, t.heroBg), `${theme.id} inkMuted/heroBg`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.inkMuted, t.surface), `${theme.id} inkMuted/surface`).toBeGreaterThanOrEqual(4.5)
      expect(contrastRatio(t.inkMuted, t.surfaceAlt), `${theme.id} inkMuted/surfaceAlt`).toBeGreaterThanOrEqual(4.5)
    }
  })
})
