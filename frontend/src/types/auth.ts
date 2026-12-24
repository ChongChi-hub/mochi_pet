export type UserRole = 'ADMIN' | 'SALES' | 'GROOMER' | 'SHIPPER' | 'CUSTOMER'

export type UserStatus = 'ACTIVE' | 'LOCKED'

export type MembershipTier = 'BRONZE' | 'SILVER' | 'GOLD' | 'PLATINUM' | 'DIAMOND'

export type MembershipSourceType = 'ORDER_ONLINE' | 'ORDER_POS' | 'SPA_BOOKING'

export const MEMBERSHIP_TIER_LABELS: Record<MembershipTier, string> = {
  BRONZE: 'Đồng',
  SILVER: 'Bạc',
  GOLD: 'Vàng',
  PLATINUM: 'Bạch kim',
  DIAMOND: 'Kim cương',
}

export const MEMBERSHIP_TIER_BADGE_CLASSES: Record<MembershipTier, string> = {
  BRONZE: 'bg-[#F5E6D3] text-[#7C4A1E] border-[#D9B99B]',
  SILVER: 'bg-[#EEF2F6] text-[#334155] border-[#CBD5E1]',
  GOLD: 'bg-[#FEF3C7] text-[#92400E] border-[#FCD34D]',
  PLATINUM: 'bg-[#E0F2FE] text-[#075985] border-[#7DD3FC]',
  DIAMOND: 'bg-[#EDE9FE] text-[#5B21B6] border-[#C4B5FD]',
}

export const MEMBERSHIP_SOURCE_LABELS: Record<MembershipSourceType, string> = {
  ORDER_ONLINE: 'Đơn hàng Online',
  ORDER_POS: 'Mua tại quầy (POS)',
  SPA_BOOKING: 'Dịch vụ Spa',
}

export interface ApiMeta {
  page: number
  size: number
  total: number
}

export interface ApiErrorPayload {
  code: string
  message: string
  details: string[]
}

export interface ApiResponse<T> {
  success: boolean
  data: T
  meta?: ApiMeta
  error?: ApiErrorPayload
}

export interface UserSummary {
  id: number
  email: string
  fullName: string
  phone: string | null
  avatarUrl: string | null
  role: UserRole
  status: UserStatus
  membershipTier?: MembershipTier
  membershipTierLabel?: string
  memberDiscountPercent?: number
  totalSpent?: number
}

export interface UserProfile extends UserSummary {
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  expiresInSeconds: number
  user: UserSummary
}

export interface RegisterRequest {
  email: string
  password: string
  fullName: string
  phone?: string
}

export interface RegisterOtpResponse {
  email: string
  expiresInSeconds: number
  resendCooldownSeconds: number
}

export interface VerifyRegistrationOtpRequest {
  email: string
  otp: string
}

export interface ResendRegistrationOtpRequest {
  email: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface ChangePasswordRequest {
  currentPassword: string
  newPassword: string
}

export interface ForgotPasswordRequest {
  email: string
}

export interface ResetPasswordRequest {
  token: string
  newPassword: string
}

export interface UpdateProfileRequest {
  fullName: string
  phone?: string
}

export interface UpdateAvatarRequest {
  avatarUrl: string
}

export interface AddressItem {
  id: number
  receiverName: string
  phone: string
  province: string
  district: string
  ward: string
  street: string
  latitude?: number | null
  longitude?: number | null
  isDefault: boolean
}

export interface AddressRequest {
  receiverName: string
  phone: string
  province: string
  district: string
  ward: string
  street: string
  latitude?: number | null
  longitude?: number | null
  isDefault: boolean
}

export interface AdminCreateUserRequest {
  email: string
  password: string
  fullName: string
  phone?: string
  role: UserRole
}

export interface AdminListUsersParams {
  page?: number
  size?: number
  role?: UserRole | ''
  status?: UserStatus | ''
}

export interface MembershipTierDefinition {
  tier: MembershipTier
  label: string
  minSpendVnd: number
  discountPercent: number
}

export interface MembershipTransactionItem {
  id: number
  sourceType: MembershipSourceType
  sourceCode: string
  amount: number
  tierBefore: MembershipTier
  tierAfter: MembershipTier
  createdAt: string
}

export interface MembershipSummaryResponse {
  currentTier: MembershipTier
  currentTierLabel: string
  discountPercent: number
  totalSpent: number
  nextTier: MembershipTier | null
  nextTierLabel: string | null
  nextTierMinSpend: number | null
  remainingToNextTier: number
  allTiers: MembershipTierDefinition[]
  recentTransactions: MembershipTransactionItem[]
}

export interface PosCustomerLookupResponse {
  id: number
  fullName: string
  phone: string | null
  email: string
  membershipTier: MembershipTier
  membershipTierLabel: string
  discountPercent: number
  totalSpent: number
}
