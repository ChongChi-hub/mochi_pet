import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { PaymentResponse, VnpayCreateResponse, VnpayReturnResponse } from '../types/commerce'

/**
 * Payment and VNPay gateway REST client.
 */
export const paymentApi = {
  async createVnpayUrl(orderCode: string): Promise<VnpayCreateResponse> {
    const res = await api.post<ApiResponse<VnpayCreateResponse>>('/payments/vnpay/create', {
      orderCode,
    })
    return res.data.data
  },

  async verifyVnpayReturn(search: string): Promise<VnpayReturnResponse> {
    const normalizedSearch = search
      ? search.startsWith('?')
        ? search
        : `?${search}`
      : ''
    const res = await api.get<ApiResponse<VnpayReturnResponse>>(
      `/payments/vnpay/return${normalizedSearch}`,
    )
    return res.data.data
  },

  async getPaymentByTxnRef(txnRef: string): Promise<PaymentResponse> {
    const res = await api.get<ApiResponse<PaymentResponse>>(
      `/payments/${encodeURIComponent(txnRef)}`,
    )
    return res.data.data
  },

  async confirmManualRefund(paymentId: number): Promise<PaymentResponse> {
    const res = await api.post<ApiResponse<PaymentResponse>>(
      `/admin/payments/${paymentId}/refund`,
    )
    return res.data.data
  },
}
