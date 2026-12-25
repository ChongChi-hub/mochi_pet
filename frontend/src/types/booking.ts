import axios from 'axios'
import { getApiErrorMessage } from '../lib/api'
import type { ApiResponse, MembershipTier } from '../types/auth'
import type {
  PaymentProvider,
  PaymentResponse,
  PaymentStatus,
  PaymentType,
  RefundBankInfo,
} from './commerce'
export type { RefundBankInfo } from './commerce'
import type { PetSpecies } from './pet'

export type ServiceType = 'SPA' | 'GROOMING' | 'HOTEL'

export type PriceRuleSpecies = 'DOG' | 'CAT' | 'ALL'

export type BookingStatus =
  | 'PENDING_DEPOSIT'
  | 'CONFIRMED'
  | 'CHECKED_IN'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'EXPIRED'
  | 'NO_SHOW'

export type BookingProgressStep =
  | 'CHECKED_IN'
  | 'BATHING'
  | 'DRYING'
  | 'TRIMMING'
  | 'DONE'

export const PROGRESS_STEP_ORDER: readonly BookingProgressStep[] = [
  'CHECKED_IN',
  'BATHING',
  'DRYING',
  'TRIMMING',
  'DONE',
] as const

export const PROGRESS_STEP_LABELS: Record<BookingProgressStep, string> = {
  CHECKED_IN: 'Đã check-in',
  BATHING: 'Tắm & Vệ sinh',
  DRYING: 'Sấy khô & Tạo phồng',
  TRIMMING: 'Cắt tỉa & Chăm sóc',
  DONE: 'Hoàn tất Spa',
}

export const SERVICE_TYPE_LABELS: Record<ServiceType, string> = {
  SPA: 'Spa thư giãn',
  GROOMING: 'Cắt tỉa lông',
  HOTEL: 'Khách sạn thú cưng',
}

export const PRICE_RULE_SPECIES_LABELS: Record<PriceRuleSpecies, string> = {
  DOG: 'Chó',
  CAT: 'Mèo',
  ALL: 'Chó & Mèo',
}

export const BOOKING_STATUS_LABELS: Record<BookingStatus, string> = {
  PENDING_DEPOSIT: 'Chờ đặt cọc 30%',
  CONFIRMED: 'Đã xác nhận',
  CHECKED_IN: 'Đã check-in',
  IN_PROGRESS: 'Đang thực hiện',
  COMPLETED: 'Hoàn thành',
  CANCELLED: 'Đã hủy',
  EXPIRED: 'Hết hạn giữ chỗ',
  NO_SHOW: 'Khách không đến',
}

export const BOOKING_STATUS_BADGE_CLASSES: Record<BookingStatus, string> = {
  PENDING_DEPOSIT: 'bg-[#FFF7E0] text-[#78350F]',
  CONFIRMED: 'bg-[var(--color-surface)] text-[var(--color-primary)]',
  CHECKED_IN: 'bg-[#E6F4F3] text-[#12303A]',
  IN_PROGRESS: 'bg-[#EEF2FF] text-[#3730A3]',
  COMPLETED: 'bg-[#ECFDF5] text-[#047857]',
  CANCELLED: 'bg-[#FFF0EB] text-[#9A3412]',
  EXPIRED: 'bg-[#F3F6F7] text-[#4A636C]',
  NO_SHOW: 'bg-[#FFF0EB] text-[#9A3412]',
}

export const BOOKING_PAYMENT_TYPE_LABELS: Record<PaymentType, string> = {
  ORDER_FULL: 'Thanh toán đơn hàng',
  BOOKING_DEPOSIT: 'Đặt cọc 30%',
  BOOKING_BALANCE: 'Thanh toán 70% còn lại',
}

export const BOOKING_PAYMENT_PROVIDER_LABELS: Record<PaymentProvider, string> = {
  PAYOS: 'PayOS (VietQR)',
  COD: 'COD',
  CASH: 'Tiền mặt tại quầy',
}

export const DAY_OF_WEEK_LABELS: Record<number, string> = {
  1: 'Thứ 2',
  2: 'Thứ 3',
  3: 'Thứ 4',
  4: 'Thứ 5',
  5: 'Thứ 6',
  6: 'Thứ 7',
  7: 'Chủ nhật',
}

export interface ServiceSummary {
  id: number
  name: string
  type: ServiceType
  description: string | null
  active: boolean
  minPrice: number | null
  maxPrice: number | null
  minDurationMinutes: number | null
  priceRulesCount: number
}

export interface ServicePriceRule {
  id: number
  serviceId: number
  species: PriceRuleSpecies
  minWeightKg: number
  maxWeightKg: number
  price: number
  durationMinutes: number
}

export interface ServiceDetail {
  id: number
  name: string
  type: ServiceType
  description: string | null
  active: boolean
  priceRules: ServicePriceRule[]
  createdAt: string
}

export interface ServiceQuote {
  serviceId: number
  serviceName: string
  serviceType: ServiceType
  petId: number
  petName: string
  petSpecies: PetSpecies
  petWeightKg: number | null
  originalPrice?: number
  memberDiscount?: number
  memberTier?: MembershipTier | null
  memberDiscountPercent?: number
  price: number
  depositAmount: number
  balanceAmount: number
  durationMinutes: number
}

export interface GroomerOption {
  id: number
  fullName: string
  email: string
}

export interface AvailabilitySlot {
  startTime: string
  endTime: string
  label: string
  availableGroomers: GroomerOption[]
}

export interface AvailabilityResponse {
  date: string
  serviceId: number
  durationMinutes: number
  slots: AvailabilitySlot[]
  groomers?: GroomerOption[]
}

export interface BookingPaymentSummary {
  id: number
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

export interface BookingSummary {
  id: number
  code: string
  status: BookingStatus
  serviceId: number
  serviceName: string
  serviceType: ServiceType
  petId: number
  petName: string
  groomerId: number
  groomerName: string
  startTime: string
  endTime: string
  originalAmount?: number
  memberDiscount?: number
  memberTier?: MembershipTier | null
  totalAmount: number
  depositAmount: number
  paidAmount: number
  holdExpiresAt: string | null
  createdAt: string
  refundPending?: boolean
}

export interface BookingProgress {
  id: number
  bookingCode: string
  step: BookingProgressStep
  note: string | null
  mediaUrl: string | null
  updatedById: number | null
  updatedByName: string | null
  createdAt: string
}

export interface UpdateBookingProgressPayload {
  step: BookingProgressStep
  note?: string
  mediaUrl?: string
}

export interface BookingDetail {
  id: number
  code: string
  status: BookingStatus
  customerId: number
  customerName: string
  serviceId: number
  serviceName: string
  serviceType: ServiceType
  petId: number
  petName: string
  groomerId: number
  groomerName: string
  startTime: string
  endTime: string
  originalAmount?: number
  memberDiscount?: number
  memberTier?: MembershipTier | null
  totalAmount: number
  depositAmount: number
  paidAmount: number
  remainingAmount: number
  holdExpiresAt: string | null
  note: string | null
  canCancel: boolean
  canReschedule: boolean
  payments: BookingPaymentSummary[]
  progressSteps?: BookingProgress[]
  createdAt: string
  updatedAt: string
}

export interface CreateBookingRequest {
  petId: number
  serviceId: number
  startTime: string
  groomerId?: number | null
  note?: string
}

export interface RescheduleBookingRequest {
  startTime: string
  groomerId?: number | null
}

export interface ListBookingsParams {
  status?: BookingStatus | ''
  page?: number
  size?: number
}

export interface AdminListBookingsParams {
  status?: BookingStatus | ''
  groomerId?: number | ''
  date?: string
  q?: string
  page?: number
  size?: number
}

export interface StaffListBookingsParams {
  status?: BookingStatus | ''
  date?: string
  groomerId?: number | ''
  page?: number
  size?: number
}

export interface AdminServiceRequest {
  name: string
  type: ServiceType
  description?: string
  active: boolean
}

export interface AdminPriceRuleRequest {
  serviceId: number
  species: PriceRuleSpecies
  minWeightKg: number
  maxWeightKg: number
  price: number
  durationMinutes: number
}

export interface StaffShift {
  id: number
  staffId: number
  dayOfWeek: number
  startTime: string
  endTime: string
}

export interface StaffShiftItemRequest {
  dayOfWeek: number
  startTime: string
  endTime: string
}

export interface BalancePaymentResponse {
  payment: PaymentResponse
  paymentUrl: string | null
  qrCode?: string | null
}

/**
 * Returns today's date in YYYY-MM-DD format in Vietnam timezone (Asia/Ho_Chi_Minh).
 */
export function getTodayDateStr(): string {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Ho_Chi_Minh',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(new Date())
}

/**
 * Formats an appointment start and end time in Vietnamese locale (Asia/Ho_Chi_Minh).
 */
export function formatBookingWindowVi(startIso: string, endIso: string): string {
  const start = new Date(startIso)
  const end = new Date(endIso)
  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime())) {
    return `${startIso} – ${endIso}`
  }
  const datePart = new Intl.DateTimeFormat('vi-VN', {
    timeZone: 'Asia/Ho_Chi_Minh',
    dateStyle: 'short',
  }).format(start)
  const timeFmt = new Intl.DateTimeFormat('vi-VN', {
    timeZone: 'Asia/Ho_Chi_Minh',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  })
  return `${datePart} · ${timeFmt.format(start)} – ${timeFmt.format(end)}`
}

/**
 * Merges a newly received progress entry into an existing list, deduplicating by id and sorting chronologically.
 */
export function mergeBookingProgress(
  existing: readonly BookingProgress[] | undefined,
  incoming: BookingProgress,
): BookingProgress[] {
  const map = new Map<number, BookingProgress>()
  for (const item of existing ?? []) {
    map.set(item.id, item)
  }
  map.set(incoming.id, incoming)
  return [...map.values()].sort((a, b) => {
    const timeDiff = new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
    if (!Number.isNaN(timeDiff) && timeDiff !== 0) {
      return timeDiff
    }
    return a.id - b.id
  })
}

/**
 * Merges multiple progress lists, deduplicating by id and sorting chronologically.
 */
export function mergeBookingProgressList(
  existing: readonly BookingProgress[] | undefined,
  incomingList: readonly BookingProgress[] | undefined,
): BookingProgress[] {
  let acc = [...(existing ?? [])]
  for (const item of incomingList ?? []) {
    acc = mergeBookingProgress(acc, item)
  }
  return acc
}

/**
 * Maps booking & availability API errors (especially 409 SLOT_TAKEN and missing pet weight) into Vietnamese.
 */
export function getBookingErrorMessage(err: unknown, fallback: string): string {
  if (axios.isAxiosError<ApiResponse<unknown>>(err)) {
    const code = err.response?.data?.error?.code
    const msg = err.response?.data?.error?.message ?? ''
    if (code === 'SLOT_TAKEN') {
      return 'Khung giờ hoặc Groomer bạn chọn vừa có người đặt. Vui lòng chọn khung giờ khác.'
    }
    const normalizedMsg = msg.toLowerCase()
    if (normalizedMsg.includes('weight') || normalizedMsg.includes('cân nặng')) {
      return 'Thú cưng chưa có thông tin cân nặng hợp lệ. Vui lòng cập nhật cân nặng trong hồ sơ thú cưng.'
    }
  }
  return getApiErrorMessage(err, fallback)
}
