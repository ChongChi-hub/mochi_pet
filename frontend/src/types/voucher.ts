export type VoucherDiscountType = 'PERCENT' | 'FIXED'

export const VOUCHER_DISCOUNT_TYPE_LABELS: Record<VoucherDiscountType, string> = {
  PERCENT: 'Phần trăm (%)',
  FIXED: 'Số tiền cố định (đ)',
}

export interface VoucherResponse {
  id: number
  code: string
  name: string
  description: string | null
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
}

export interface VoucherPreviewResponse {
  code: string
  name: string
  discountType: VoucherDiscountType
  discountAmount: number
  remainingCount: number
}
