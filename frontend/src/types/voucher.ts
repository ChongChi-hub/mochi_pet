export type VoucherScope = 'ORDER' | 'SHIPPING'

export type VoucherDiscountType = 'PERCENT' | 'FIXED' | 'FREE_SHIP'

export const VOUCHER_SCOPE_LABELS: Record<VoucherScope, string> = {
  ORDER: 'Giảm giá đơn hàng',
  SHIPPING: 'Ưu đãi phí vận chuyển',
}

export const VOUCHER_DISCOUNT_TYPE_LABELS: Record<VoucherDiscountType, string> = {
  PERCENT: 'Phần trăm (%)',
  FIXED: 'Số tiền cố định (đ)',
  FREE_SHIP: 'Miễn phí vận chuyển (100%)',
}

export interface VoucherResponse {
  id: number
  code: string
  name: string
  description: string | null
  voucherScope?: VoucherScope
  discountType: VoucherDiscountType
  discountValue: number
  maxDiscountAmount: number | null
  minOrderAmount: number | null
  usageLimit: number
  usedCount: number
  remainingCount: number
  startsAt: string
  endsAt: string
  isActive: boolean
  createdAt: string
  updatedAt: string
}

export interface AdminVoucherRequest {
  code: string
  name: string
  description?: string | null
  voucherScope?: VoucherScope
  discountType: VoucherDiscountType
  discountValue: number
  maxDiscountAmount?: number | null
  minOrderAmount?: number | null
  usageLimit: number
  startsAt: string
  endsAt: string
  isActive?: boolean
}

export interface VoucherPreviewRequest {
  code: string
  subtotal: number
  shippingFee?: number
}

export interface VoucherPreviewResponse {
  code: string
  name: string
  voucherScope?: VoucherScope
  discountType: VoucherDiscountType
  discountAmount: number
  remainingCount: number
}
