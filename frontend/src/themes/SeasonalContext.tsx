import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { ACTIVE_THEME } from './registry'
import type { SeasonalThemeConfig } from './types'

interface SeasonalContextValue {
  theme: SeasonalThemeConfig
  effectsEnabled: boolean
  setEffectsEnabled: (enabled: boolean) => void
  reducedMotion: boolean
}

const SeasonalContext = createContext<SeasonalContextValue | null>(null)

export function SeasonalProvider({ children }: { children: ReactNode }) {
  const [effectsEnabled, setEffectsEnabled] = useState(true)
  const [reducedMotion, setReducedMotion] = useState(false)

  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)')
    setReducedMotion(mq.matches)
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches)
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])

  const theme = ACTIVE_THEME

  useEffect(() => {
    const root = document.documentElement
    root.setAttribute('data-season', theme.id)
    root.style.setProperty('--color-primary', theme.tokens.primary)
    root.style.setProperty('--color-primary-hover', theme.tokens.primaryHover)
    root.style.setProperty('--color-accent', theme.tokens.accent)
    root.style.setProperty('--color-accent-hover', theme.tokens.accentHover)
    root.style.setProperty('--color-badge', theme.tokens.badge)
    root.style.setProperty('--color-surface', theme.tokens.surface)
    root.style.setProperty('--color-surface-alt', theme.tokens.surfaceAlt)
    root.style.setProperty('--color-ink', theme.tokens.ink)
    root.style.setProperty('--color-ink-muted', theme.tokens.inkMuted)
    root.style.setProperty('--color-hero-bg', theme.tokens.heroBg)
    root.style.setProperty('--header-accent-border', theme.tokens.headerAccentBorder)
  }, [theme])

  return (
    <SeasonalContext.Provider
      value={{
        theme,
        effectsEnabled,
        setEffectsEnabled,
        reducedMotion,
      }}
    >
      {children}
    </SeasonalContext.Provider>
  )
}

export function useSeasonalTheme() {
  const ctx = useContext(SeasonalContext)
  if (!ctx) {
    throw new Error('useSeasonalTheme must be used inside SeasonalProvider')
  }
  return ctx
}
