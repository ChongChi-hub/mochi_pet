import { christmasTheme } from './seasons/christmas'
import { defaultTheme } from './seasons/defaultTheme'
import { newYearTheme } from './seasons/newYear'
import type { SeasonId, SeasonalThemeConfig } from './types'

export const DEFAULT_ACTIVE_SEASON: SeasonId = 'christmas'

export const SEASON_REGISTRY: Record<SeasonId, SeasonalThemeConfig> = {
  default: defaultTheme,
  christmas: christmasTheme,
  new_year: newYearTheme,
}

export const ACTIVE_THEME: SeasonalThemeConfig = SEASON_REGISTRY[DEFAULT_ACTIVE_SEASON]

export const SEASON_LIST: SeasonalThemeConfig[] = [
  defaultTheme,
  christmasTheme,
  newYearTheme,
]

export function isSeasonId(value: string | null | undefined): value is SeasonId {
  return value === 'default' || value === 'christmas' || value === 'new_year'
}

export function resolveSeasonTheme(seasonId?: string | null): SeasonalThemeConfig {
  if (isSeasonId(seasonId)) {
    return SEASON_REGISTRY[seasonId]
  }
  return SEASON_REGISTRY[DEFAULT_ACTIVE_SEASON]
}
