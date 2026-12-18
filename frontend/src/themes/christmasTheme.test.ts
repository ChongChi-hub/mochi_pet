import { describe, expect, it } from 'vitest'
import { DEFAULT_ACTIVE_SEASON, SEASON_LIST, SEASON_REGISTRY } from './registry'
import { christmasTheme } from './seasons/christmas'

describe('Christmas-only theme configuration', () => {
  it('locks the 5 brand hex tokens and snow effect', () => {
    expect(christmasTheme.id).toBe('christmas')
    expect(christmasTheme.effect).toBe('snow')
    expect(christmasTheme.decorationStyle).toBe('garland-lights')
    expect(christmasTheme.tokens.primary).toBe('#0E7C7B')
    expect(christmasTheme.tokens.accent).toBe('#FF7A59')
    expect(christmasTheme.tokens.badge).toBe('#FFC857')
    expect(christmasTheme.tokens.surface).toBe('#DDF1EE')
    expect(christmasTheme.tokens.ink).toBe('#12303A')
  })

  it('registers christmas as the sole active theme in registry', () => {
    expect(DEFAULT_ACTIVE_SEASON).toBe('christmas')
    expect(SEASON_LIST).toHaveLength(1)
    expect(SEASON_LIST[0]).toBe(christmasTheme)
    expect(Object.keys(SEASON_REGISTRY)).toEqual(['christmas'])
  })

  it('ensures mockStore and removed seasonal files do not exist', () => {
    const removedFiles = import.meta.glob([
      '../data/mockStore.ts',
      './seasons/default.ts',
      './seasons/newYear.ts',
      '../components/CartDrawer.tsx',
    ])
    expect(Object.keys(removedFiles)).toEqual([])
  })
})
