import type { ProductStatus } from './catalog'

export type RevenueGroupBy = 'DAY' | 'MONTH'

export interface DashboardSummaryResponse {
  from: string
  to: string
  totalRevenue: number
  orderRevenue: number
  bookingDepositRevenue: number
  bookingBalanceRevenue: number
  refundedAmount: number
  totalOrders: number
  completedOrders: number
  totalBookings: number
  completedBookings: number
  activeCustomers: number
  lowStockCount: number
}

export interface RevenuePointResponse {
  period: string
  totalRevenue: number
  orderRevenue: number
  bookingDepositRevenue: number
  bookingBalanceRevenue: number
  transactionCount: number
}

export interface RevenueReportResponse {
  from: string
  to: string
  groupBy: RevenueGroupBy
  totalRevenue: number
  points: RevenuePointResponse[]
}

export interface TopProductReportItem {
  productId: number
  variantId: number
  productName: string
  variantName: string
  sku: string
  unitsSold: number
  grossRevenue: number
}

export interface BookingUtilizationItem {
  groomerId: number
  groomerName: string
  groomerEmail: string
  bookedMinutes: number
  shiftMinutes: number
  bookingCount: number
  completedCount: number
  utilizationPercent: number
}

export interface LowStockReportItem {
  variantId: number
  productId: number
  productName: string
  productSlug: string
  variantName: string
  sku: string
  stockQty: number
  price: number
  productStatus: ProductStatus
}

export interface DashboardSummaryParams {
  from?: string
  to?: string
  lowStockThreshold?: number
}

export interface RevenueReportParams {
  from?: string
  to?: string
  groupBy?: RevenueGroupBy
}

export interface TopProductsParams {
  from?: string
  to?: string
  limit?: number
}

export interface BookingUtilizationParams {
  from?: string
  to?: string
}

export interface LowStockParams {
  threshold?: number
  page?: number
  size?: number
}
