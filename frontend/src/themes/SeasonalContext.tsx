import {
  createContext,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from 'react'
import { QueryClientContext, useQuery } from '@tanstack/react-query'
import { themeApi } from '../lib/themeApi'
import {
  ACTIVE_THEME,
  DEFAULT_ACTIVE_SEASON,
  resolveSeasonTheme,
} from './registry'
import type { SeasonalThemeConfig } from './types'

interface SeasonalContextValue {
  theme: SeasonalThemeConfig
  effectsEnabled: boolean
  setEffectsEnabled: (enabled: boolean) => void
  reducedMotion: boolean
}

const SeasonalContext = createContext<SeasonalContextValue | null>(null)

function SeasonalStateProvider({
  theme,
  children,
}: {
  theme: SeasonalThemeConfig
  children: ReactNode
}) {
  const [effectsEnabled, setEffectsEnabled] = useState(true)
  const [reducedMotion, setReducedMotion] = useState(false)

  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)')
    setReducedMotion(mq.matches)
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches)
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])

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
    root.style.setProperty('--color-dark-surface', theme.tokens.darkSurface)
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

function SeasonalQueryBridge({ children }: { children: ReactNode }) {
  const themeQuery = useQuery({
    queryKey: ['site-theme'],
    queryFn: async () => {
      try {
        return await themeApi.getActiveTheme()
      } catch {
        return { activeTheme: DEFAULT_ACTIVE_SEASON, updatedAt: null }
      }
    },
    retry: false,
    staleTime: 30_000,
    refetchOnWindowFocus: true,
  })

  const theme = resolveSeasonTheme(themeQuery.data?.activeTheme)
  return <SeasonalStateProvider theme={theme}>{children}</SeasonalStateProvider>
}

export function SeasonalProvider({ children }: { children: ReactNode }) {
  const queryClient = useContext(QueryClientContext)
  if (!queryClient) {
    return <SeasonalStateProvider theme={ACTIVE_THEME}>{children}</SeasonalStateProvider>
  }
  return <SeasonalQueryBridge>{children}</SeasonalQueryBridge>
}

export function useSeasonalTheme() {
  const ctx = useContext(SeasonalContext)
  if (!ctx) {
    throw new Error('useSeasonalTheme must be used inside SeasonalProvider')
  }
  return ctx
}
