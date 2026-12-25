import { describe, expect, it } from 'vitest'
import {
  DEFAULT_ACTIVE_SEASON,
  SEASON_LIST,
  SEASON_REGISTRY,
  resolveSeasonTheme,
} from './registry'
import { christmasTheme } from './seasons/christmas'
import { defaultTheme } from './seasons/defaultTheme'
import { newYearTheme } from './seasons/newYear'

describe('Storefront seasonal theme registry', () => {
  it('registers default, christmas, and new_year themes with distinct palettes, dark surfaces, and effects', () => {
    expect(DEFAULT_ACTIVE_SEASON).toBe('christmas')
    expect(SEASON_LIST).toHaveLength(3)
    expect(Object.keys(SEASON_REGISTRY)).toEqual(['default', 'christmas', 'new_year'])

    expect(defaultTheme.effect).toBe('none')
    expect(defaultTheme.decorationStyle).toBe('none')
    expect(defaultTheme.announcement).toBeNull()
    expect(defaultTheme.tokens.primary).toBe('#0B6B6A')
    expect(defaultTheme.tokens.darkSurface).toBe('#12303A')

    expect(christmasTheme.effect).toBe('snow')
    expect(christmasTheme.decorationStyle).toBe('garland-lights')
    expect(christmasTheme.tokens.primary).toBe('#166534')
    expect(christmasTheme.tokens.accent).toBe('#DC2626')
    expect(christmasTheme.tokens.darkSurface).toBe('#0E3B26')

    expect(newYearTheme.effect).toBe('petals')
    expect(newYearTheme.decorationStyle).toBe('lanterns')
    expect(newYearTheme.tokens.primary).toBe('#B91C1C')
    expect(newYearTheme.tokens.accent).toBe('#B45309')
    expect(newYearTheme.tokens.darkSurface).toBe('#6B0F1A')
  })

  it('resolves unknown or empty theme ids safely back to default active season', () => {
    expect(resolveSeasonTheme('new_year')).toBe(newYearTheme)
    expect(resolveSeasonTheme('default')).toBe(defaultTheme)
    expect(resolveSeasonTheme('christmas')).toBe(christmasTheme)
    expect(resolveSeasonTheme('unknown')).toBe(christmasTheme)
    expect(resolveSeasonTheme(null)).toBe(christmasTheme)
  })
})
