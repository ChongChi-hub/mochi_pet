import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type {
  AdminListSupportTicketsParams,
  CreateSupportTicketRequest,
  SupportTicketDetailResponse,
  SupportTicketResponse,
  SupportTicketStatus,
} from '../types/support'

/**
 * Customer and admin REST client for CSKH support tickets and threaded messages.
 */
export const supportApi = {
  async listCustomerTickets(
    page = 0,
    size = 20,
  ): Promise<{ items: SupportTicketResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<SupportTicketResponse[]>>('/support/tickets', {
      params: { page, size },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? { page, size, total: res.data.data.length },
    }
  },

  async createCustomerTicket(
    payload: CreateSupportTicketRequest,
  ): Promise<SupportTicketDetailResponse> {
    const res = await api.post<ApiResponse<SupportTicketDetailResponse>>(
      '/support/tickets',
      payload,
    )
    return res.data.data
  },

  async getCustomerTicket(id: number): Promise<SupportTicketDetailResponse> {
    const res = await api.get<ApiResponse<SupportTicketDetailResponse>>(
      `/support/tickets/${id}`,
    )
    return res.data.data
  },

  async sendCustomerMessage(
    id: number,
    content: string,
  ): Promise<SupportTicketDetailResponse> {
    const res = await api.post<ApiResponse<SupportTicketDetailResponse>>(
      `/support/tickets/${id}/messages`,
      { content },
    )
    return res.data.data
  },

  async listAdminTickets(
    params: AdminListSupportTicketsParams = {},
  ): Promise<{ items: SupportTicketResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<SupportTicketResponse[]>>(
      '/admin/support/tickets',
      {
        params: {
          status: params.status || undefined,
          unreadOnly: params.unreadOnly ? true : undefined,
          q: params.q?.trim() || undefined,
          page: params.page ?? 0,
          size: params.size ?? 20,
        },
      },
    )
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page: params.page ?? 0,
        size: params.size ?? 20,
        total: res.data.data.length,
      },
    }
  },

  async getAdminTicket(id: number): Promise<SupportTicketDetailResponse> {
    const res = await api.get<ApiResponse<SupportTicketDetailResponse>>(
      `/admin/support/tickets/${id}`,
    )
    return res.data.data
  },

  async replyAdminTicket(
    id: number,
    content: string,
  ): Promise<SupportTicketDetailResponse> {
    const res = await api.post<ApiResponse<SupportTicketDetailResponse>>(
      `/admin/support/tickets/${id}/reply`,
      { content },
    )
    return res.data.data
  },

  async updateAdminTicketStatus(
    id: number,
    status: SupportTicketStatus,
  ): Promise<SupportTicketDetailResponse> {
    const res = await api.put<ApiResponse<SupportTicketDetailResponse>>(
      `/admin/support/tickets/${id}/status`,
      { status },
    )
    return res.data.data
  },
}
