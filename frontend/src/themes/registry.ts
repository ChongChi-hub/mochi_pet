import { christmasTheme } from './seasons/christmas'
import type { SeasonId, SeasonalThemeConfig } from './types'

export const DEFAULT_ACTIVE_SEASON: SeasonId = 'christmas'

export const ACTIVE_THEME: SeasonalThemeConfig = christmasTheme

export const SEASON_REGISTRY: Record<SeasonId, SeasonalThemeConfig> = {
  christmas: christmasTheme,
}

export const SEASON_LIST: SeasonalThemeConfig[] = [christmasTheme]
