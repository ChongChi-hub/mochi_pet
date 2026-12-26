import { christmasTheme } from './seasons/christmas'
import { defaultTheme } from './seasons/defaultTheme'
import { hungKingsTheme } from './seasons/hungKings'
import { midAutumnTheme } from './seasons/midAutumn'
import { nationalDayTheme } from './seasons/nationalDay'
import { newYearTheme } from './seasons/newYear'
import { tetNguyenDanTheme } from './seasons/tetNguyenDan'
import { vietnamCultureTheme } from './seasons/vietnamCulture'
import type { SeasonId, SeasonalThemeConfig } from './types'

export const DEFAULT_ACTIVE_SEASON: SeasonId = 'christmas'

export const SEASON_REGISTRY: Record<SeasonId, SeasonalThemeConfig> = {
  default: defaultTheme,
  new_year: newYearTheme,
  tet_nguyen_dan: tetNguyenDanTheme,
  christmas: christmasTheme,
  hung_kings: hungKingsTheme,
  national_day: nationalDayTheme,
  mid_autumn: midAutumnTheme,
  vietnam_culture: vietnamCultureTheme,
}

export const ACTIVE_THEME: SeasonalThemeConfig = SEASON_REGISTRY[DEFAULT_ACTIVE_SEASON]

export const SEASON_LIST: SeasonalThemeConfig[] = [
  defaultTheme,
  tetNguyenDanTheme,
  newYearTheme,
  christmasTheme,
  hungKingsTheme,
  nationalDayTheme,
  midAutumnTheme,
  vietnamCultureTheme,
]

export function isSeasonId(value: string | null | undefined): value is SeasonId {
  return Boolean(value && value in SEASON_REGISTRY)
}

export function resolveSeasonTheme(seasonId?: string | null): SeasonalThemeConfig {
  if (isSeasonId(seasonId)) {
    return SEASON_REGISTRY[seasonId]
  }
  return SEASON_REGISTRY[DEFAULT_ACTIVE_SEASON]
}
