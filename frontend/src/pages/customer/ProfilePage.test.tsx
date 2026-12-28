import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { authApi, userApi } from '../../lib/api'
import { uploadApi } from '../../lib/uploadApi'
import { useAuthStore } from '../../stores/authStore'
import type { UserProfile } from '../../types/auth'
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

  it('uploads user avatar from device via uploadApi and updates profile', async () => {
    vi.spyOn(userApi, 'getMe').mockResolvedValue(BASE_PROFILE)
    vi.spyOn(userApi, 'listAddresses').mockResolvedValue([])
    const uploadSpy = vi
      .spyOn(uploadApi, 'uploadImage')
      .mockResolvedValueOnce('https://res.cloudinary.com/demo/image/upload/v1/avatar.jpg')
    const updateAvatarSpy = vi.spyOn(userApi, 'updateAvatar').mockResolvedValueOnce({
      ...BASE_PROFILE,
      avatarUrl: 'https://res.cloudinary.com/demo/image/upload/v1/avatar.jpg',
    })

    renderProfile()

    const fileInput = await screen.findByLabelText(/Tải ảnh từ thiết bị/i)
    const file = new File(['avatar-bytes'], 'avatar.png', { type: 'image/png' })
    fireEvent.change(fileInput, { target: { files: [file] } })

    await waitFor(() => {
      expect(uploadSpy).toHaveBeenCalledWith(file, 'profiles')
      expect(updateAvatarSpy).toHaveBeenCalledWith({
        avatarUrl: 'https://res.cloudinary.com/demo/image/upload/v1/avatar.jpg',
      })
      expect(screen.getByText('Đã cập nhật ảnh đại diện.')).toBeTruthy()
    })
  })

  it('pins coordinates via map GPS in address form and submits them with createAddress', async () => {
    vi.spyOn(userApi, 'getMe').mockResolvedValue(BASE_PROFILE)
    vi.spyOn(userApi, 'listAddresses').mockResolvedValue([])
    const createAddrSpy = vi.spyOn(userApi, 'createAddress').mockResolvedValueOnce({
      id: 77,
      receiverName: 'Mochi Owner',
      phone: '0901112233',
      province: 'TP.HCM',
      district: 'Quận 1',
      ward: 'Bến Nghé',
      street: '10 Đồng Khởi',
      latitude: 10.7755,
      longitude: 106.7033,
      isDefault: false,
    })

    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: {
        getCurrentPosition: (ok: PositionCallback) =>
          ok({
            coords: { latitude: 10.7755, longitude: 106.7033 },
          } as GeolocationPosition),
      },
    })

    renderProfile()

    fireEvent.click(await screen.findByRole('button', { name: /Thêm địa chỉ/i }))
    expect(await screen.findByTestId('profile-address-map')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Vị trí hiện tại \(GPS\)/i }))
    expect(await screen.findByText(/Đã ghim tọa độ: 10\.77550, 106\.70330/)).toBeTruthy()

    fireEvent.change(screen.getByLabelText('Tỉnh / Thành phố'), { target: { value: 'TP.HCM' } })
    fireEvent.change(screen.getByLabelText('Quận / Huyện'), { target: { value: 'Quận 1' } })
    fireEvent.change(screen.getByLabelText('Phường / Xã'), { target: { value: 'Bến Nghé' } })
    fireEvent.change(screen.getByLabelText('Số nhà, tên đường'), {
      target: { value: '10 Đồng Khởi' },
    })

    fireEvent.click(screen.getByRole('button', { name: /Lưu địa chỉ/i }))

    await waitFor(() => {
      expect(createAddrSpy).toHaveBeenCalledWith({
        receiverName: 'Mochi Owner',
        phone: '0901112233',
        province: 'TP.HCM',
        district: 'Quận 1',
        ward: 'Bến Nghé',
        street: '10 Đồng Khởi',
        latitude: 10.7755,
        longitude: 106.7033,
        isDefault: false,
      })
    })
  })
})
