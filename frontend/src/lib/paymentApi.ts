import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { BalancePaymentResponse } from '../types/booking'
import type { PaymentResponse, VnpayCreateResponse, VnpayReturnResponse } from '../types/commerce'

export type VnpayCreateTarget =
  | string
  | {
      orderCode?: string
      bookingCode?: string
    }

/**
 * Payment and VNPay gateway REST client.
 */
export const paymentApi = {
  async createVnpayUrl(target: VnpayCreateTarget): Promise<VnpayCreateResponse> {
    const payload = typeof target === 'string' ? { orderCode: target } : target
    const res = await api.post<ApiResponse<VnpayCreateResponse>>('/payments/vnpay/create', payload)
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

  async recordBookingBalancePayment(
    bookingCode: string,
    provider: 'CASH' | 'VNPAY',
  ): Promise<BalancePaymentResponse> {
    const res = await api.post<ApiResponse<BalancePaymentResponse>>(
      `/admin/bookings/${encodeURIComponent(bookingCode)}/balance-payment`,
      { provider },
    )
    return res.data.data
  },
}
