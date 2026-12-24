import { api } from './api'
import type { SeasonId } from '../themes/types'
import type { ApiResponse } from '../types/auth'

export interface SiteThemeResponse {
  activeTheme: SeasonId
  updatedAt: string | null
}

/**
 * Public and admin REST client for the site-wide storefront visual theme.
 */
export const themeApi = {
  async getActiveTheme(): Promise<SiteThemeResponse> {
    const res = await api.get<ApiResponse<SiteThemeResponse>>('/theme')
    return res.data.data
  },

  async updateActiveTheme(activeTheme: SeasonId): Promise<SiteThemeResponse> {
    const res = await api.put<ApiResponse<SiteThemeResponse>>('/admin/theme', {
      activeTheme,
    })
    return res.data.data
  },
}
