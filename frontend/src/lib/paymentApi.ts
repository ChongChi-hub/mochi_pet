import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { BalancePaymentResponse } from '../types/booking'
import type {
  PayosCreateResponse,
  PayosReturnResponse,
  PaymentResponse,
  RefundBankInfoRequest,
} from '../types/commerce'

export type PayosCreateTarget =
  | string
  | {
      orderCode?: string
      bookingCode?: string
    }

/**
 * Payment and PayOS VietQR gateway REST client.
 */
export const paymentApi = {
  async createPayosPayment(target: PayosCreateTarget): Promise<PayosCreateResponse> {
    const payload = typeof target === 'string' ? { orderCode: target } : target
    const res = await api.post<ApiResponse<PayosCreateResponse>>('/payments/payos/create', payload)
    return res.data.data
  },

  async verifyPayosReturn(search: string): Promise<PayosReturnResponse> {
    const normalizedSearch = search
      ? search.startsWith('?')
        ? search
        : `?${search}`
      : ''
    const res = await api.get<ApiResponse<PayosReturnResponse>>(
      `/payments/payos/return${normalizedSearch}`,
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

  async submitRefundBankInfo(
    paymentId: number,
    payload: RefundBankInfoRequest,
  ): Promise<PaymentResponse> {
    const res = await api.put<ApiResponse<PaymentResponse>>(
      `/payments/${paymentId}/refund-bank-info`,
      payload,
    )
    return res.data.data
  },

  async recordBookingBalancePayment(
    bookingCode: string,
    provider: 'CASH' | 'PAYOS',
  ): Promise<BalancePaymentResponse> {
    const res = await api.post<ApiResponse<BalancePaymentResponse>>(
      `/admin/bookings/${encodeURIComponent(bookingCode)}/balance-payment`,
      { provider },
    )
    return res.data.data
  },
}
