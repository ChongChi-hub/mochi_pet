import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type {
  AdminVoucherRequest,
  VoucherPreviewRequest,
  VoucherPreviewResponse,
  VoucherResponse,
} from '../types/voucher'

/**
 * Public, customer, and admin REST client for promotional vouchers.
 */
export const voucherApi = {
  async listAvailableVouchers(): Promise<VoucherResponse[]> {
    const res = await api.get<ApiResponse<VoucherResponse[]>>('/vouchers/available')
    return res.data.data
  },

  async previewVoucher(payload: VoucherPreviewRequest): Promise<VoucherPreviewResponse> {
    const res = await api.post<ApiResponse<VoucherPreviewResponse>>('/vouchers/preview', payload)
    return res.data.data
  },

  async listAdminVouchers(): Promise<VoucherResponse[]> {
    const res = await api.get<ApiResponse<VoucherResponse[]>>('/admin/vouchers')
    return res.data.data
  },

  async createVoucher(payload: AdminVoucherRequest): Promise<VoucherResponse> {
    const res = await api.post<ApiResponse<VoucherResponse>>('/admin/vouchers', payload)
    return res.data.data
  },

  async updateVoucher(id: number, payload: AdminVoucherRequest): Promise<VoucherResponse> {
    const res = await api.put<ApiResponse<VoucherResponse>>(`/admin/vouchers/${id}`, payload)
    return res.data.data
  },

  async updateVoucherStatus(id: number, isActive: boolean): Promise<VoucherResponse> {
    const res = await api.put<ApiResponse<VoucherResponse>>(
      `/admin/vouchers/${id}/status`,
      { isActive },
    )
    return res.data.data
  },
}
