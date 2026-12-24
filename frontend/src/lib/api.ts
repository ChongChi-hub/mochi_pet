import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { useAuthStore } from '../stores/authStore'
import type {
  AddressItem,
  AddressRequest,
  AdminCreateUserRequest,
  AdminListUsersParams,
  ApiMeta,
  ApiResponse,
  AuthResponse,
  ChangePasswordRequest,
  ForgotPasswordRequest,
  LoginRequest,
  MembershipSummaryResponse,
  RegisterOtpResponse,
  RegisterRequest,
  ResendRegistrationOtpRequest,
  ResetPasswordRequest,
  UpdateAvatarRequest,
  UpdateProfileRequest,
  UserProfile,
  UserRole,
  UserStatus,
  VerifyRegistrationOtpRequest,
} from '../types/auth'

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1'

const PUBLIC_AUTH_PATHS = [
  '/auth/login',
  '/auth/register',
  '/auth/register/verify-otp',
  '/auth/register/resend-otp',
  '/auth/refresh',
  '/auth/forgot-password',
  '/auth/reset-password',
]

const NO_RETRY_401_PATHS = [
  '/auth/login',
  '/auth/logout',
  '/auth/refresh',
  '/auth/change-password',
  '/auth/register',
  '/auth/register/verify-otp',
  '/auth/register/resend-otp',
  '/auth/forgot-password',
  '/auth/reset-password',
]

const PUBLIC_FRONTEND_ROUTES = new Set([
  '/',
  '/login',
  '/register',
  '/forgot-password',
  '/reset-password',
  '/payment/payos-return',
])

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

let refreshPromise: Promise<AuthResponse> | null = null

export const browserNavigation = {
  assign(url: string) {
    window.location.assign(url)
  },
}

function isPublicFrontendRoute(pathname: string): boolean {
  const normalizedPath = pathname.replace(/\/+$/, '') || '/'
  return (
    PUBLIC_FRONTEND_ROUTES.has(normalizedPath) ||
    normalizedPath === '/products' ||
    normalizedPath.startsWith('/products/') ||
    normalizedPath === '/services' ||
    normalizedPath.startsWith('/services/')
  )
}

function redirectToLogin() {
  if (typeof window === 'undefined') {
    return
  }
  if (!isPublicFrontendRoute(window.location.pathname)) {
    browserNavigation.assign('/login')
  }
}

api.interceptors.request.use((config) => {
  const url = config.url ?? ''
  const isPublicAuth = PUBLIC_AUTH_PATHS.some((path) => url.includes(path))
  const token = useAuthStore.getState().accessToken

  if (!isPublicAuth && token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const originalRequest = error.config as RetryableRequestConfig | undefined
    const status = error.response?.status
    const url = originalRequest?.url ?? ''

    if (
      status !== 401 ||
      !originalRequest ||
      originalRequest._retry ||
      NO_RETRY_401_PATHS.some((path) => url.includes(path))
    ) {
      return Promise.reject(error)
    }

    const refreshToken = useAuthStore.getState().refreshToken
    if (!refreshToken) {
      useAuthStore.getState().clearAuth()
      redirectToLogin()
      return Promise.reject(error)
    }

    try {
      if (!refreshPromise) {
        refreshPromise = axios
          .post<ApiResponse<AuthResponse>>(
            `${API_BASE_URL}/auth/refresh`,
            { refreshToken },
            { headers: { 'Content-Type': 'application/json' } },
          )
          .then((res) => {
            const authData = res.data.data
            useAuthStore.getState().setAuth(authData)
            return authData
          })
          .finally(() => {
            refreshPromise = null
          })
      }

      const authData = await refreshPromise
      originalRequest._retry = true
      originalRequest.headers.Authorization = `Bearer ${authData.accessToken}`
      return api(originalRequest)
    } catch (refreshError) {
      useAuthStore.getState().clearAuth()
      redirectToLogin()
      return Promise.reject(refreshError)
    }
  },
)

export function getApiErrorMessage(err: unknown, fallback = 'Đã xảy ra lỗi, vui lòng thử lại.'): string {
  if (axios.isAxiosError<ApiResponse<unknown>>(err)) {
    const apiErr = err.response?.data?.error
    if (apiErr) {
      if (apiErr.details && apiErr.details.length > 0) {
        return `${apiErr.message}: ${apiErr.details.join(', ')}`
      }
      return apiErr.message || fallback
    }
    if (err.message) {
      if (
        err.message === 'Network Error' ||
        err.message.startsWith('Request failed with status code')
      ) {
        return fallback
      }
      return err.message
    }
  } else if (err instanceof Error && err.message) {
    return err.message
  }
  return fallback
}

export const authApi = {
  async register(payload: RegisterRequest): Promise<RegisterOtpResponse> {
    const res = await api.post<ApiResponse<RegisterOtpResponse>>('/auth/register', payload)
    return res.data.data
  },

  async verifyRegistrationOtp(payload: VerifyRegistrationOtpRequest): Promise<AuthResponse> {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/register/verify-otp', payload)
    return res.data.data
  },

  async resendRegistrationOtp(payload: ResendRegistrationOtpRequest): Promise<RegisterOtpResponse> {
    const res = await api.post<ApiResponse<RegisterOtpResponse>>('/auth/register/resend-otp', payload)
    return res.data.data
  },

  async login(payload: LoginRequest): Promise<AuthResponse> {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/login', payload)
    return res.data.data
  },

  async logout(refreshToken: string): Promise<void> {
    await api.post<ApiResponse<null>>('/auth/logout', { refreshToken })
  },

  async changePassword(payload: ChangePasswordRequest): Promise<void> {
    await api.post<ApiResponse<null>>('/auth/change-password', payload)
  },

  async forgotPassword(payload: ForgotPasswordRequest): Promise<void> {
    await api.post<ApiResponse<null>>('/auth/forgot-password', payload)
  },

  async resetPassword(payload: ResetPasswordRequest): Promise<void> {
    await api.post<ApiResponse<null>>('/auth/reset-password', payload)
  },
}

export const userApi = {
  async getMe(): Promise<UserProfile> {
    const res = await api.get<ApiResponse<UserProfile>>('/users/me')
    return res.data.data
  },

  async getMembership(): Promise<MembershipSummaryResponse> {
    const res = await api.get<ApiResponse<MembershipSummaryResponse>>('/users/me/membership')
    return res.data.data
  },

  async updateMe(payload: UpdateProfileRequest): Promise<UserProfile> {
    const res = await api.put<ApiResponse<UserProfile>>('/users/me', payload)
    return res.data.data
  },

  async updateAvatar(payload: UpdateAvatarRequest): Promise<UserProfile> {
    const res = await api.put<ApiResponse<UserProfile>>('/users/me/avatar', payload)
    return res.data.data
  },

  async listAddresses(): Promise<AddressItem[]> {
    const res = await api.get<ApiResponse<AddressItem[]>>('/users/me/addresses')
    return res.data.data
  },

  async createAddress(payload: AddressRequest): Promise<AddressItem> {
    const res = await api.post<ApiResponse<AddressItem>>('/users/me/addresses', payload)
    return res.data.data
  },

  async updateAddress(id: number, payload: AddressRequest): Promise<AddressItem> {
    const res = await api.put<ApiResponse<AddressItem>>(`/users/me/addresses/${id}`, payload)
    return res.data.data
  },

  async deleteAddress(id: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/users/me/addresses/${id}`)
  },
}

export const adminApi = {
  async listUsers(params: AdminListUsersParams): Promise<{ items: UserProfile[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<UserProfile[]>>('/admin/users', {
      params: {
        page: params.page ?? 0,
        size: params.size ?? 20,
        role: params.role || undefined,
        status: params.status || undefined,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? { page: params.page ?? 0, size: params.size ?? 20, total: res.data.data.length },
    }
  },

  async createUser(payload: AdminCreateUserRequest): Promise<UserProfile> {
    const res = await api.post<ApiResponse<UserProfile>>('/admin/users', payload)
    return res.data.data
  },

  async updateUserRole(id: number, role: UserRole): Promise<UserProfile> {
    const res = await api.put<ApiResponse<UserProfile>>(`/admin/users/${id}/role`, { role })
    return res.data.data
  },

  async updateUserStatus(id: number, status: UserStatus): Promise<UserProfile> {
    const res = await api.put<ApiResponse<UserProfile>>(`/admin/users/${id}/status`, { status })
    return res.data.data
  },
}
