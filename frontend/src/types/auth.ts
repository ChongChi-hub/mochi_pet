export type UserRole = 'ADMIN' | 'SALES' | 'GROOMER' | 'SHIPPER' | 'CUSTOMER'

export type UserStatus = 'ACTIVE' | 'LOCKED'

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
