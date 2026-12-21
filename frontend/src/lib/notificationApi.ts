import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type {
  ListNotificationsParams,
  NotificationItem,
  UnreadCountResponse,
} from '../types/notification'

/**
 * Authenticated REST client for user notifications and unread badge state.
 */
export const notificationApi = {
  async listNotifications(
    params: ListNotificationsParams = {},
  ): Promise<{ items: NotificationItem[]; meta: ApiMeta }> {
    const page = params.page ?? 0
    const size = params.size ?? 20
    const res = await api.get<ApiResponse<NotificationItem[]>>('/notifications', {
      params: {
        unreadOnly: params.unreadOnly,
        page,
        size,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page,
        size,
        total: res.data.data.length,
      },
    }
  },

  async getUnreadCount(): Promise<UnreadCountResponse> {
    const res = await api.get<ApiResponse<UnreadCountResponse>>('/notifications/unread-count')
    return res.data.data
  },

  async markAsRead(id: number): Promise<NotificationItem> {
    const res = await api.put<ApiResponse<NotificationItem>>(`/notifications/${id}/read`)
    return res.data.data
  },

  async markAllAsRead(): Promise<UnreadCountResponse> {
    const res = await api.put<ApiResponse<UnreadCountResponse>>('/notifications/read-all')
    return res.data.data
  },
}
