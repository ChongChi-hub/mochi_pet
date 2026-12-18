import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { authApi, userApi } from '../lib/api'
import { useAuthStore } from '../stores/authStore'
import type { UserProfile } from '../types/auth'
import { ProfilePage } from './ProfilePage'

const BASE_PROFILE: UserProfile = {
  id: 2,
  email: 'mochi@petcare.local',
  fullName: 'Mochi Owner',
  phone: '0901112233',
  avatarUrl: null,
  role: 'CUSTOMER',
  status: 'ACTIVE',
  createdAt: '2026-12-18T00:00:00Z',
}

function LoginProbe() {
  const location = useLocation()
  const state = location.state as { statusMessage?: string } | null
  return (
    <div>
      <div>Login Screen</div>
      {state?.statusMessage && <div role="status">{state.statusMessage}</div>}
    </div>
  )
}

function renderProfile(queryClient?: QueryClient) {
  const client =
    queryClient ??
    new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })
  return {
    client,
    ...render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={['/profile']}>
          <Routes>
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/login" element={<LoginProbe />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    ),
  }
}

describe('ProfilePage', () => {
  beforeEach(() => {
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-user',
      refreshToken: 'rt-user',
      expiresInSeconds: 900,
      user: BASE_PROFILE,
    })
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('preserves unsaved form edits across background meQuery refetches', async () => {
    vi.spyOn(userApi, 'getMe').mockResolvedValue(BASE_PROFILE)
    vi.spyOn(userApi, 'listAddresses').mockResolvedValue([])

    const { client } = renderProfile()

    const nameInput = (await screen.findByLabelText('Họ và tên')) as HTMLInputElement
    expect(nameInput.value).toBe('Mochi Owner')

    fireEvent.change(nameInput, { target: { value: 'Unsaved Edited Name' } })
    expect(nameInput.value).toBe('Unsaved Edited Name')

    // Simulate background refetch returning server data
    await client.invalidateQueries({ queryKey: ['users', 'me'] })
    await waitFor(() => expect(userApi.getMe).toHaveBeenCalledTimes(2))

    expect((screen.getByLabelText('Họ và tên') as HTMLInputElement).value).toBe(
      'Unsaved Edited Name',
    )
  })

  it('shows inline error banner when meQuery fails', async () => {
    vi.spyOn(userApi, 'getMe').mockRejectedValue(new Error('Không thể kết nối máy chủ'))
    vi.spyOn(userApi, 'listAddresses').mockResolvedValue([])

    renderProfile()

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Không thể kết nối máy chủ')
    })
  })

  it('clears authStore and navigates to /login with status message after password change', async () => {
    vi.spyOn(userApi, 'getMe').mockResolvedValue(BASE_PROFILE)
    vi.spyOn(userApi, 'listAddresses').mockResolvedValue([])
    const changePwdSpy = vi.spyOn(authApi, 'changePassword').mockResolvedValueOnce()

    renderProfile()

    fireEvent.change(await screen.findByLabelText('Mật khẩu hiện tại'), {
      target: { value: 'OldPass123!' },
    })
    fireEvent.change(screen.getByLabelText('Mật khẩu mới'), {
      target: { value: 'NewPass123!' },
    })
    fireEvent.change(screen.getByLabelText('Xác nhận mật khẩu mới'), {
      target: { value: 'NewPass123!' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Cập nhật mật khẩu' }))

    await waitFor(() => {
      expect(screen.getByText('Login Screen')).toBeTruthy()
    })

    expect(changePwdSpy.mock.calls[0][0]).toEqual({
      currentPassword: 'OldPass123!',
      newPassword: 'NewPass123!',
    })
    expect(useAuthStore.getState().accessToken).toBeNull()
    expect(useAuthStore.getState().refreshToken).toBeNull()
    expect(screen.getByRole('status').textContent).toContain('Đổi mật khẩu thành công')
  })
})
