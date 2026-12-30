import axios from 'axios'
import type { ApiResponse, MembershipTier } from './auth'
import { getApiErrorMessage } from '../lib/api'

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'PROCESSING'
  | 'READY_FOR_SHIPPING'
  | 'SHIPPING'
  | 'DELIVERY_FAILED'
  | 'COMPLETED'
  | 'CANCELLED'

export type OrderPaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED'

export type OrderChannel = 'ONLINE' | 'POS'

export type PaymentMethod = 'COD' | 'PAYOS' | 'CASH'

export type PaymentStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUND_PENDING' | 'REFUNDED'

export type PaymentType = 'ORDER_FULL' | 'BOOKING_DEPOSIT' | 'BOOKING_BALANCE'

export type PaymentProvider = 'PAYOS' | 'COD' | 'CASH'

export type NameTagType = 'NONE' | 'BOSS' | 'SEN' | 'BOTH'

export const NAME_TAG_PRICING: Record<NameTagType, number> = {
  NONE: 0,
  BOSS: 39_000,
  SEN: 39_000,
  BOTH: 69_000,
}

export const NAME_TAG_LABELS: Record<NameTagType, string> = {
  NONE: 'Không làm thẻ tên',
  BOSS: 'Thẻ tên cho Boss',
  SEN: 'Thẻ tên cho Sen',
  BOTH: 'Combo thẻ tên Boss & Sen',
}

export const FREE_SHIPPING_THRESHOLD = 500_000
export const STANDARD_SHIPPING_FEE = 30_000

export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'Chờ thanh toán',
  CONFIRMED: 'Đã xác nhận',
  PROCESSING: 'Đang chuẩn bị',
  READY_FOR_SHIPPING: 'Chờ shipper nhận',
  SHIPPING: 'Đang giao hàng',
  DELIVERY_FAILED: 'Giao không thành công',
  COMPLETED: 'Hoàn thành',
  CANCELLED: 'Đã hủy',
}

export const PAYMENT_STATUS_LABELS: Record<OrderPaymentStatus, string> = {
  PENDING: 'Chưa thanh toán',
  PAID: 'Đã thanh toán',
  FAILED: 'Thanh toán thất bại',
  REFUNDED: 'Đã hoàn tiền',
}

export const PAYMENT_METHOD_LABELS: Record<PaymentMethod, string> = {
  COD: 'Thanh toán khi nhận hàng (COD)',
  PAYOS: 'Chuyển khoản / PayOS (VietQR)',
  CASH: 'Tiền mặt tại quầy',
}

export const ORDER_CHANNEL_LABELS: Record<OrderChannel, string> = {
  ONLINE: 'Đơn giao online',
  POS: 'Mua tại quầy',
}

export const LATEST_PAYMENT_STATUS_LABELS: Record<PaymentStatus, string> = {
  PENDING: 'Đang chờ thanh toán',
  SUCCESS: 'Giao dịch thành công',
  FAILED: 'Giao dịch thất bại',
  REFUND_PENDING: 'Chờ hoàn tiền thủ công',
  REFUNDED: 'Đã hoàn tiền',
}

export const ORDER_STATUS_BADGE_CLASSES: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'bg-[#FFF7E0] text-[#78350F]',
  CONFIRMED: 'bg-[var(--color-surface)] text-[#0B6B6A]',
  PROCESSING: 'bg-[#E6F4F3] text-[#12303A]',
  READY_FOR_SHIPPING: 'bg-[#FEF3C7] text-[#92400E]',
  SHIPPING: 'bg-[#EEF2FF] text-[#3730A3]',
  DELIVERY_FAILED: 'bg-[#FFF0EB] text-[#9A3412]',
  COMPLETED: 'bg-[#ECFDF5] text-[#047857]',
  CANCELLED: 'bg-[#FFF0EB] text-[#9A3412]',
}

export const PAYMENT_STATUS_BADGE_CLASSES: Record<OrderPaymentStatus, string> = {
  PENDING: 'bg-[#F3F6F7] text-[#4A636C]',
  PAID: 'bg-[#ECFDF5] text-[#047857]',
  FAILED: 'bg-[#FFF0EB] text-[#9A3412]',
  REFUNDED: 'bg-[#FFF7E0] text-[#78350F]',
}

export interface CartItemResponse {
  id: number
  variantId: number
  productId: number
  productName: string
  productSlug: string
  variantName: string
  sku: string
  unitPrice: number
  quantity: number
  stockQty: number
  lineTotal: number
  imageUrl: string | null
  available: boolean
}

export interface CartResponse {
  items: CartItemResponse[]
  totalQuantity: number
  subtotal: number
}

export interface AddCartItemRequest {
  variantId: number
  quantity: number
}

export interface UpdateCartItemRequest {
  quantity: number
}

export interface CheckoutRequest {
  addressId?: number | null
  receiverName?: string
  receiverPhone?: string
  shippingAddress?: string
  paymentMethod: PaymentMethod
  note?: string
  shippingLatitude?: number | null
  shippingLongitude?: number | null
  voucherCode?: string | null
  shippingVoucherCode?: string | null
  nameTagType?: NameTagType
  nameTagBossName?: string | null
  nameTagSenName?: string | null
}

export interface ShippingQuoteRequest {
  addressId?: number | null
  shippingLatitude?: number | null
  shippingLongitude?: number | null
  subtotal: number
}

export interface ShippingQuoteResponse {
  branchId: number | null
  branchName: string | null
  branchAddress: string | null
  branchLat: number | null
  branchLng: number | null
  distanceKm: number | null
  shippingFee: number
  freeShippingApplied: boolean
}

export interface OrderLocationPayload {
  orderCode: string
  latitude: number
  longitude: number
  currentRoad?: string | null
  updatedAt: string
}

export interface OrderSummaryResponse {
  id: number
  code: string
  status: OrderStatus
  paymentMethod: PaymentMethod
  paymentStatus: OrderPaymentStatus
  total: number
  itemCount: number
  receiverName: string
  receiverPhone: string
  shipperId?: number | null
  shipperName?: string | null
  shipperPhone?: string | null
  deliveryFailureReason?: string | null
  deliveryFailedAt?: string | null
  deliveryAttemptCount?: number | null
  branchId?: number | null
  branchName?: string | null
  shippingDistanceKm?: number | null
  shippingLat?: number | null
  shippingLng?: number | null
  shipperLat?: number | null
  shipperLng?: number | null
  shipperLocationUpdatedAt?: string | null
  voucherCode?: string | null
  shippingVoucherCode?: string | null
  shippingDiscount?: number
  orderChannel?: OrderChannel
  memberDiscount?: number
  memberTier?: MembershipTier | null
  shipperCurrentRoad?: string | null
  refundPending?: boolean
  nameTagType?: NameTagType
  nameTagBossName?: string | null
  nameTagSenName?: string | null
  nameTagFee?: number
  createdAt: string
}

export interface OrderItemResponse {
  id: number
  variantId: number
  productName: string
  variantName: string
  sku: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface RefundBankInfo {
  bankCode: string
  bankName: string
  accountNumber: string
  accountName: string
  submittedAt?: string | null
}

export interface RefundBankInfoRequest {
  bankCode: string
  bankName: string
  accountNumber: string
  accountName: string
}

export interface OrderDetailResponse {
  id: number
  code: string
  status: OrderStatus
  paymentMethod: PaymentMethod
  paymentStatus: OrderPaymentStatus
  subtotal: number
  shippingFee: number
  discount: number
  total: number
  receiverName: string
  receiverPhone: string
  shippingAddress: string
  note: string | null
  canCancel: boolean
  latestPaymentId: number | null
  latestPaymentTxnRef: string | null
  latestPaymentStatus: PaymentStatus | null
  latestRefundBankInfo?: RefundBankInfo | null
  latestPaymentRefundedAt?: string | null
  shipperId?: number | null
  shipperName?: string | null
  shipperPhone?: string | null
  shipperAssignedAt?: string | null
  deliveredAt?: string | null
  deliveryFailureReason?: string | null
  deliveryFailedAt?: string | null
  deliveryAttemptCount?: number | null
  branchId?: number | null
  branchName?: string | null
  shippingDistanceKm?: number | null
  shippingLat?: number | null
  shippingLng?: number | null
  shipperLat?: number | null
  shipperLng?: number | null
  shipperLocationUpdatedAt?: string | null
  voucherCode?: string | null
  shippingVoucherCode?: string | null
  shippingDiscount?: number
  orderChannel?: OrderChannel
  memberDiscount?: number
  memberTier?: MembershipTier | null
  shipperCurrentRoad?: string | null
  nameTagType?: NameTagType
  nameTagBossName?: string | null
  nameTagSenName?: string | null
  nameTagFee?: number
  items: OrderItemResponse[]
  createdAt: string
  updatedAt: string
}

export interface PosCheckoutItemRequest {
  variantId: number
  quantity: number
}

export interface PosCheckoutRequest {
  items: PosCheckoutItemRequest[]
  paymentMethod: 'CASH' | 'PAYOS'
  customerName?: string
  customerPhone?: string
  customerId?: number | null
  branchId?: number | null
  voucherCode?: string | null
  note?: string
}

export interface PosCheckoutResponse {
  order: OrderDetailResponse
  paymentUrl: string | null
  qrCode: string | null
  txnRef: string | null
  payosLinkAvailable: boolean
}

export type ShipperOrderScope = 'AVAILABLE' | 'MINE'

export interface ShipperListOrdersParams {
  scope?: ShipperOrderScope
  status?: OrderStatus | ''
  q?: string
  page?: number
  size?: number
}

export interface ListOrdersParams {
  status?: OrderStatus | ''
  page?: number
  size?: number
}

export interface AdminListOrdersParams {
  status?: OrderStatus | ''
  paymentMethod?: PaymentMethod | ''
  q?: string
  page?: number
  size?: number
}

export interface PayosCreateResponse {
  checkoutUrl: string
  qrCode: string
  paymentLinkId: string
  txnRef: string
  payosOrderCode: number
  amount: number
  orderCode: string | null
  bookingCode: string | null
}

export interface PayosReturnResponse {
  verified: boolean
  success: boolean
  status: string
  orderCode: string | null
  bookingCode: string | null
  txnRef: string | null
  amount: number | null
  message: string
}

export interface PaymentResponse {
  id: number
  orderId: number | null
  orderCode: string | null
  bookingId?: number | null
  bookingCode?: string | null
  paymentType: PaymentType
  provider: PaymentProvider
  txnRef: string
  amount: number
  status: PaymentStatus
  paidAt: string | null
  createdAt: string
  refundBankInfo?: RefundBankInfo | null
  refundedAt?: string | null
}

/**
 * Calculates shipping fee matching server Checkout rules (>= 500.000đ free, else 30.000đ).
 */
export function calculateShippingFee(subtotal: number): number {
  if (subtotal <= 0) return 0
  return subtotal >= FREE_SHIPPING_THRESHOLD ? 0 : STANDARD_SHIPPING_FEE
}

/**
 * Formats an ISO timestamp string into Vietnamese locale date-time.
 */
export function formatDateTimeVi(isoString: string): string {
  const date = new Date(isoString)
  if (Number.isNaN(date.getTime())) {
    return isoString
  }
  return new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'short',
    timeStyle: 'short',
    timeZone: 'Asia/Ho_Chi_Minh',
  }).format(date)
}

/**
 * Maps commerce API errors (especially 409 OUT_OF_STOCK) into clear Vietnamese messages.
 */
export function getCommerceErrorMessage(err: unknown, fallback: string): string {
  if (axios.isAxiosError<ApiResponse<unknown>>(err)) {
    const code = err.response?.data?.error?.code
    if (code === 'OUT_OF_STOCK') {
      return 'Sản phẩm không đủ tồn kho hoặc đã ngừng bán. Vui lòng điều chỉnh số lượng.'
    }
  }
  return getApiErrorMessage(err, fallback)
}
