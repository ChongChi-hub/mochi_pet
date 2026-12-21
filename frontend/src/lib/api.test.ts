import axios, { AxiosError, type AxiosAdapter, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { api, authApi, browserNavigation } from './api'
import { useAuthStore } from '../stores/authStore'
import type { AuthResponse, UserSummary } from '../types/auth'

const SAMPLE_USER: UserSummary = {
  id: 10,
  email: 'customer@petcare.local',
  fullName: 'Khách Hàng',
  phone: '0901234567',
  avatarUrl: null,
  role: 'CUSTOMER',
  status: 'ACTIVE',
}

function makeAxiosError(
  status: number,
  config: InternalAxiosRequestConfig,
  code = 'UNAUTHORIZED',
): AxiosError {
  const response: AxiosResponse = {
    status,
    statusText: 'Error',
    headers: {},
    config,
    data: {
      success: false,
      error: { code, message: 'Auth failed' },
    },
  }
  return new AxiosError('Request failed', String(status), config, null, response)
}

describe('api interceptors', () => {
  const originalAdapter = api.defaults.adapter

  beforeEach(() => {
    useAuthStore.getState().setAuth({
      accessToken: 'expired-access',
      refreshToken: 'valid-refresh',
      expiresInSeconds: 900,
      user: SAMPLE_USER,
    })
    window.history.pushState({}, '', '/profile')
  })

  afterEach(() => {
    api.defaults.adapter = originalAdapter
    useAuthStore.getState().clearAuth()
    window.history.pushState({}, '', '/')
    vi.restoreAllMocks()
  })

  it('performs single-flight refresh for concurrent 401 responses and retries with new token', async () => {
    const adapterCalls: Array<{ url: string; auth?: string }> = []
    const customAdapter: AxiosAdapter = async (config) => {
      const authHeader = config.headers?.Authorization as string | undefined
      adapterCalls.push({ url: config.url ?? '', auth: authHeader })

      if (authHeader === 'Bearer expired-access') {
        throw makeAxiosError(401, config)
      }

      return {
        data: { success: true, data: { ok: true, url: config.url } },
        status: 200,
        statusText: 'OK',
        headers: {},
        config,
      }
    }
    api.defaults.adapter = customAdapter

    let resolveRefresh!: (value: AxiosResponse<{ success: boolean; data: AuthResponse }>) => void
    const refreshDeferred = new Promise<AxiosResponse<{ success: boolean; data: AuthResponse }>>((resolve) => {
      resolveRefresh = resolve
    })

    const refreshSpy = vi.spyOn(axios, 'post').mockReturnValueOnce(refreshDeferred)

    const req1 = api.get('/users/me')
    const req2 = api.get('/users/me/addresses')

    await vi.waitFor(() => {
      expect(refreshSpy).toHaveBeenCalledTimes(1)
    })
    expect(refreshSpy).toHaveBeenCalledWith(
      expect.stringContaining('/auth/refresh'),
      { refreshToken: 'valid-refresh' },
      expect.objectContaining({ headers: { 'Content-Type': 'application/json' } }),
    )

    resolveRefresh({
      status: 200,
      statusText: 'OK',
      headers: {},
      config: {} as InternalAxiosRequestConfig,
      data: {
        success: true,
        data: {
          accessToken: 'fresh-access',
          refreshToken: 'fresh-refresh',
          expiresInSeconds: 900,
          user: SAMPLE_USER,
        },
      },
    })

    const [res1, res2] = await Promise.all([req1, req2])
    expect(res1.status).toBe(200)
    expect(res2.status).toBe(200)
    expect(useAuthStore.getState().accessToken).toBe('fresh-access')
    expect(useAuthStore.getState().refreshToken).toBe('fresh-refresh')
    expect(adapterCalls.filter((c) => c.auth === 'Bearer fresh-access')).toHaveLength(2)
  })

  it('skips 401 refresh when /auth/logout returns 401', async () => {
    api.defaults.adapter = async (config) => {
      throw makeAxiosError(401, config)
    }
    const refreshSpy = vi.spyOn(axios, 'post')

    await expect(authApi.logout('valid-refresh')).rejects.toThrow()
    expect(refreshSpy).not.toHaveBeenCalled()
  })

  it('clears authStore on refresh failure and skips redirect on public routes', async () => {
    api.defaults.adapter = async (config) => {
      throw makeAxiosError(401, config)
    }
    vi.spyOn(axios, 'post').mockRejectedValueOnce(new Error('Refresh token invalid'))
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    window.history.pushState({}, '', '/reset-password')
    await expect(api.get('/users/me')).rejects.toThrow('Refresh token invalid')

    expect(useAuthStore.getState().accessToken).toBeNull()
    expect(useAuthStore.getState().refreshToken).toBeNull()
    expect(useAuthStore.getState().user).toBeNull()
    expect(assignSpy).not.toHaveBeenCalled()

    // On protected route, refresh failure clears auth and redirects to /login
    useAuthStore.getState().setAuth({
      accessToken: 'expired-access',
      refreshToken: 'valid-refresh',
      expiresInSeconds: 900,
      user: SAMPLE_USER,
    })
    window.history.pushState({}, '', '/profile')
    vi.spyOn(axios, 'post').mockRejectedValueOnce(new Error('Refresh token invalid'))

    await expect(api.get('/users/me')).rejects.toThrow('Refresh token invalid')
    expect(useAuthStore.getState().accessToken).toBeNull()
    expect(assignSpy).toHaveBeenCalledWith('/login')
  })

  it('treats /payment/payos-return as a public route and skips redirect on refresh failure', async () => {
    api.defaults.adapter = async (config) => {
      throw makeAxiosError(401, config)
    }
    vi.spyOn(axios, 'post').mockRejectedValueOnce(new Error('Refresh token invalid'))
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    window.history.pushState({}, '', '/payment/payos-return?orderCode=1734760000123&cancel=false')
    await expect(api.get('/users/me')).rejects.toThrow('Refresh token invalid')

    expect(useAuthStore.getState().accessToken).toBeNull()
    expect(assignSpy).not.toHaveBeenCalled()
  })

  it('treats /services and /services/:id as public routes and skips redirect on refresh failure', async () => {
    api.defaults.adapter = async (config) => {
      throw makeAxiosError(401, config)
    }
    vi.spyOn(axios, 'post').mockRejectedValueOnce(new Error('Refresh token invalid'))
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    window.history.pushState({}, '', '/services')
    await expect(api.get('/users/me')).rejects.toThrow('Refresh token invalid')
    expect(assignSpy).not.toHaveBeenCalled()

    useAuthStore.getState().setAuth({
      accessToken: 'expired-access',
      refreshToken: 'valid-refresh',
      expiresInSeconds: 900,
      user: SAMPLE_USER,
    })
    vi.spyOn(axios, 'post').mockRejectedValueOnce(new Error('Refresh token invalid'))
    window.history.pushState({}, '', '/services/12')
    await expect(api.get('/users/me')).rejects.toThrow('Refresh token invalid')
    expect(assignSpy).not.toHaveBeenCalled()
  })

  it('treats registration OTP endpoints as public auth routes without Authorization header or 401 refresh', async () => {
    const capturedRequests: Array<{ url: string; auth?: string }> = []
    api.defaults.adapter = async (config) => {
      capturedRequests.push({
        url: config.url ?? '',
        auth: config.headers?.Authorization as string | undefined,
      })

      if (config.url === '/auth/register/verify-otp' && config.data?.includes('000000')) {
        throw makeAxiosError(401, config)
      }

      if (config.url === '/auth/register/verify-otp') {
        return {
          status: 201,
          statusText: 'Created',
          headers: {},
          config,
          data: {
            success: true,
            data: {
              accessToken: 'new-access',
              refreshToken: 'new-refresh',
              expiresInSeconds: 900,
              user: SAMPLE_USER,
            },
          },
        }
      }

      return {
        status: 200,
        statusText: 'OK',
        headers: {},
        config,
        data: {
          success: true,
          data: {
            email: 'new@petcare.local',
            expiresInSeconds: 300,
            resendCooldownSeconds: 60,
          },
        },
      }
    }

    const refreshSpy = vi.spyOn(axios, 'post')

    const regRes = await authApi.register({
      email: 'new@petcare.local',
      password: 'Password123!',
      fullName: 'Người Dùng Mới',
    })
    expect(regRes.email).toBe('new@petcare.local')

    const resendRes = await authApi.resendRegistrationOtp({ email: 'new@petcare.local' })
    expect(resendRes.resendCooldownSeconds).toBe(60)

    const verifyRes = await authApi.verifyRegistrationOtp({ email: 'new@petcare.local', otp: '123456' })
    expect(verifyRes.accessToken).toBe('new-access')

    await expect(
      authApi.verifyRegistrationOtp({ email: 'new@petcare.local', otp: '000000' }),
    ).rejects.toThrow()

    expect(capturedRequests.every((req) => req.auth === undefined)).toBe(true)
    expect(refreshSpy).not.toHaveBeenCalled()
  })
})
