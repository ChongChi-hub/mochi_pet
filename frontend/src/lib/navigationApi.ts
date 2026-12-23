import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { NavigationBadgesResponse } from '../types/navigation'

/**
 * Authenticated REST client for role-scoped navigation badge counters.
 */
export const navigationApi = {
  async getBadges(): Promise<NavigationBadgesResponse> {
    const res = await api.get<ApiResponse<NavigationBadgesResponse>>('/navigation/badges')
    return res.data.data
  },
}
