import { api } from './api'
import type { ApiMeta, ApiResponse, PosCustomerLookupResponse } from '../types/auth'
import type {
  AdminListOrdersParams,
  CheckoutRequest,
  ListOrdersParams,
  OrderDetailResponse,
  OrderStatus,
  OrderSummaryResponse,
  PosCheckoutRequest,
  PosCheckoutResponse,
  RefundBankInfoRequest,
  ShipperListOrdersParams,
  ShipperOrderScope,
  ShippingQuoteRequest,
  ShippingQuoteResponse,
} from '../types/commerce'

export type { ShipperOrderScope }

/**
 * Customer and staff order REST client.
 */
export const orderApi = {
  async quoteShipping(payload: ShippingQuoteRequest): Promise<ShippingQuoteResponse> {
    const res = await api.post<ApiResponse<ShippingQuoteResponse>>(
      '/orders/shipping-quote',
      payload,
    )
    return res.data.data
  },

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

  async cancelOrder(
    code: string,
    refundBankInfo?: RefundBankInfoRequest,
  ): Promise<OrderDetailResponse> {
    const url = `/orders/${encodeURIComponent(code)}/cancel`
    const res = refundBankInfo
      ? await api.post<ApiResponse<OrderDetailResponse>>(url, refundBankInfo)
      : await api.post<ApiResponse<OrderDetailResponse>>(url)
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

  async createPosOrder(payload: PosCheckoutRequest): Promise<PosCheckoutResponse> {
    const res = await api.post<ApiResponse<PosCheckoutResponse>>('/admin/orders/pos', payload)
    return res.data.data
  },

  async searchPosCustomers(q: string): Promise<PosCustomerLookupResponse[]> {
    const trimmed = q.trim()
    if (!trimmed) {
      return []
    }
    const res = await api.get<ApiResponse<PosCustomerLookupResponse[]>>('/admin/orders/pos/customers', {
      params: { q: trimmed },
    })
    return res.data.data
  },

  async confirmPosBankTransfer(code: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/admin/orders/${encodeURIComponent(code)}/confirm-pos-transfer`,
    )
    return res.data.data
  },

  async cancelPosOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/admin/orders/${encodeURIComponent(code)}/cancel-pos`,
    )
    return res.data.data
  },

  async listShipperOrders(
    params: ShipperListOrdersParams = {},
  ): Promise<{ items: OrderSummaryResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<OrderSummaryResponse[]>>('/shipper/orders', {
      params: {
        scope: params.scope ?? 'AVAILABLE',
        status: params.status || undefined,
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

  async getShipperOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.get<ApiResponse<OrderDetailResponse>>(
      `/shipper/orders/${encodeURIComponent(code)}`,
    )
    return res.data.data
  },

  async acceptShipperOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/shipper/orders/${encodeURIComponent(code)}/accept`,
    )
    return res.data.data
  },

  async completeShipperOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/shipper/orders/${encodeURIComponent(code)}/complete`,
    )
    return res.data.data
  },

  async failShipperOrder(code: string, reason: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/shipper/orders/${encodeURIComponent(code)}/fail`,
      { reason },
    )
    return res.data.data
  },

  async redeliverShipperOrder(code: string): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/shipper/orders/${encodeURIComponent(code)}/redeliver`,
    )
    return res.data.data
  },

  async updateShipperLocation(
    code: string,
    payload: { latitude: number; longitude: number; currentRoad?: string | null },
  ): Promise<OrderDetailResponse> {
    const res = await api.post<ApiResponse<OrderDetailResponse>>(
      `/shipper/orders/${encodeURIComponent(code)}/location`,
      payload,
    )
    return res.data.data
  },
}
