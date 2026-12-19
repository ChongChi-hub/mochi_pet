import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type {
  AdminListOrdersParams,
  CheckoutRequest,
  ListOrdersParams,
  OrderDetailResponse,
  OrderStatus,
  OrderSummaryResponse,
} from '../types/commerce'

/**
 * Customer and staff order REST client.
 */
export const orderApi = {
  async checkout(payload: CheckoutRequest): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>('/orders/checkout', payload)
    return res.data.data
  },

  async listOrders(
    params: ListOrdersParams = {},
  ): Promise<{ items: OrderSummaryResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<OrderSummaryResponse[]>>('/orders', {
      params: {
        status: params.status || undefined,
        page: params.page ?? 0,
        size: params.size ?? 10,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page: params.page ?? 0,
        size: params.size ?? 10,
        total: res.data.data.length,
      },
    }
  },

  async getOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.get<ApiResponse<OrderDetailResponse>>(
      `/orders/${encodeURIComponent(code)}`,
    )
    return res.data.data
  },

  async cancelOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/orders/${encodeURIComponent(code)}/cancel`,
    )
    return res.data.data
  },

  async listAdminOrders(
    params: AdminListOrdersParams = {},
  ): Promise<{ items: OrderSummaryResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<OrderSummaryResponse[]>>('/admin/orders', {
      params: {
        status: params.status || undefined,
        paymentMethod: params.paymentMethod || undefined,
        q: params.q?.trim() || undefined,
        page: params.page ?? 0,
        size: params.size ?? 20,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page: params.page ?? 0,
        size: params.size ?? 20,
        total: res.data.data.length,
      },
    }
  },

  async getAdminOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.get<ApiResponse<OrderDetailResponse>>(
      `/admin/orders/${encodeURIComponent(code)}`,
    )
    return res.data.data
  },

  async updateAdminOrderStatus(
    code: string,
    status: OrderStatus,
  ): Promise<OrderDetailResponse> {
    const res = await api.put<ApiResponse<OrderDetailResponse>>(
      `/admin/orders/${encodeURIComponent(code)}/status`,
      { status },
    )
    return res.data.data
  },
}
