import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type {
  BookingUtilizationItem,
  BookingUtilizationParams,
  DashboardSummaryParams,
  DashboardSummaryResponse,
  LowStockParams,
  LowStockReportItem,
  RevenueReportParams,
  RevenueReportResponse,
  TopProductReportItem,
  TopProductsParams,
} from '../types/report'

/**
 * REST client for Admin/Staff revenue dashboard and operational reporting endpoints.
 */
export const reportApi = {
  async getDashboardSummary(
    params: DashboardSummaryParams = {},
  ): Promise<DashboardSummaryResponse> {
    const res = await api.get<ApiResponse<DashboardSummaryResponse>>('/admin/dashboard/summary', {
      params: {
        from: params.from || undefined,
        to: params.to || undefined,
        lowStockThreshold:
          params.lowStockThreshold !== undefined ? params.lowStockThreshold : undefined,
      },
    })
    return res.data.data
  },

  async getRevenueReport(params: RevenueReportParams = {}): Promise<RevenueReportResponse> {
    const res = await api.get<ApiResponse<RevenueReportResponse>>('/admin/reports/revenue', {
      params: {
        from: params.from || undefined,
        to: params.to || undefined,
        groupBy: params.groupBy || undefined,
      },
    })
    return res.data.data
  },

  async getTopProducts(params: TopProductsParams = {}): Promise<TopProductReportItem[]> {
    const res = await api.get<ApiResponse<TopProductReportItem[]>>('/admin/reports/top-products', {
      params: {
        from: params.from || undefined,
        to: params.to || undefined,
        limit: params.limit !== undefined ? params.limit : undefined,
      },
    })
    return res.data.data
  },

  async getBookingUtilization(
    params: BookingUtilizationParams = {},
  ): Promise<BookingUtilizationItem[]> {
    const res = await api.get<ApiResponse<BookingUtilizationItem[]>>(
      '/admin/reports/booking-utilization',
      {
        params: {
          from: params.from || undefined,
          to: params.to || undefined,
        },
      },
    )
    return res.data.data
  },

  async getLowStock(
    params: LowStockParams = {},
  ): Promise<{ items: LowStockReportItem[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<LowStockReportItem[]>>('/admin/reports/low-stock', {
      params: {
        threshold: params.threshold !== undefined ? params.threshold : undefined,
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
}
