import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { authApi } from '../../lib/api'
import { useAuthStore } from '../../stores/authStore'
import { RegisterPage } from './RegisterPage'

function renderRegister() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/register']}>
        <Routes>
          <Route path="/" element={<div>Home Screen</div>} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/login" element={<div>Login Screen</div>} />
          <Route path="/profile" element={<div>Profile Screen</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

function fillStepOneForm(overrides?: {
  fullName?: string
  email?: string
  phone?: string
  password?: string
  confirmPassword?: string
}) {
  fireEvent.change(screen.getByLabelText('Họ và tên'), {
    target: { value: overrides?.fullName ?? 'Nguyễn Minh Anh' },
  })
  fireEvent.change(screen.getByLabelText('Email'), {
    target: { value: overrides?.email ?? 'minhanh@example.com' },
  })
  fireEvent.change(screen.getByLabelText('Số điện thoại (tùy chọn)'), {
    target: { value: overrides?.phone ?? '0901234567' },
  })
  fireEvent.change(screen.getByLabelText('Mật khẩu (tối thiểu 8 ký tự)'), {
    target: { value: overrides?.password ?? 'SecurePass123!' },
  })
  fireEvent.change(screen.getByLabelText('Xác nhận mật khẩu'), {
    target: { value: overrides?.confirmPassword ?? 'SecurePass123!' },
  })
}

describe('RegisterPage', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('validates password length and confirmation on Step 1 without calling API', () => {
    const registerSpy = vi.spyOn(authApi, 'register')
    renderRegister()

    fillStepOneForm({ password: 'short', confirmPassword: 'short' })
    fireEvent.click(screen.getByRole('button', { name: 'Gửi mã OTP xác thực' }))

    expect(screen.getByRole('alert').textContent).toContain('Mật khẩu phải có ít nhất 8 ký tự.')
    expect(registerSpy).not.toHaveBeenCalled()

    fillStepOneForm({ password: 'Password123!', confirmPassword: 'Different123!' })
    fireEvent.click(screen.getByRole('button', { name: 'Gửi mã OTP xác thực' }))

    expect(screen.getByRole('alert').textContent).toContain('Mật khẩu xác nhận không khớp.')
    expect(registerSpy).not.toHaveBeenCalled()
  })

  it('submits Step 1 and transitions to Step 2 showing pending email and disabled resend countdown', async () => {
    const registerSpy = vi.spyOn(authApi, 'register').mockResolvedValueOnce({
      email: 'minhanh@example.com',
      expiresInSeconds: 300,
      resendCooldownSeconds: 60,
    })

    renderRegister()

    fillStepOneForm({
      fullName: '  Nguyễn Minh Anh  ',
      email: '  minhanh@example.com  ',
      phone: '   ',
    })
    fireEvent.click(screen.getByRole('button', { name: 'Gửi mã OTP xác thực' }))

    await waitFor(() => {
      expect(screen.getByLabelText(/Mã OTP/i)).toBeTruthy()
    })

    expect(registerSpy).toHaveBeenCalledWith({
      fullName: 'Nguyễn Minh Anh',
      email: 'minhanh@example.com',
      phone: undefined,
      password: 'SecurePass123!',
    })
    expect(screen.getByText('minhanh@example.com')).toBeTruthy()
    expect(screen.getByText(/5 phút/)).toBeTruthy()

    const resendBtn = screen.getByRole('button', { name: 'Gửi lại mã OTP (60s)' }) as HTMLButtonElement
    expect(resendBtn.disabled).toBe(true)
  })

  it('validates 6-digit OTP on Step 2 and displays API error alert on failed verification', async () => {
    vi.spyOn(authApi, 'register').mockResolvedValueOnce({
      email: 'minhanh@example.com',
      expiresInSeconds: 300,
      resendCooldownSeconds: 60,
    })
    const verifySpy = vi
      .spyOn(authApi, 'verifyRegistrationOtp')
      .mockRejectedValueOnce(new Error('Mã OTP không đúng hoặc đã hết hạn.'))

    renderRegister()
    fillStepOneForm()
    fireEvent.click(screen.getByRole('button', { name: 'Gửi mã OTP xác thực' }))

    await waitFor(() => {
      expect(screen.getByLabelText(/Mã OTP/i)).toBeTruthy()
    })

    const otpInput = screen.getByLabelText(/Mã OTP/i)
    fireEvent.change(otpInput, { target: { value: '123' } })
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận & Tạo tài khoản' }))

    expect(screen.getByRole('alert').textContent).toContain('6 chữ số')
    expect(verifySpy).not.toHaveBeenCalled()

    fireEvent.change(otpInput, { target: { value: '654321' } })
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận & Tạo tài khoản' }))

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Mã OTP không đúng hoặc đã hết hạn.')
    })
    expect(verifySpy).toHaveBeenCalledWith({
      email: 'minhanh@example.com',
      otp: '654321',
    })
  })

  it('verifies valid 6-digit OTP, updates authStore, and navigates to /profile', async () => {
    vi.spyOn(authApi, 'register').mockResolvedValueOnce({
      email: 'minhanh@example.com',
      expiresInSeconds: 300,
      resendCooldownSeconds: 60,
    })
    const verifySpy = vi.spyOn(authApi, 'verifyRegistrationOtp').mockResolvedValueOnce({
      accessToken: 'jwt-reg-123',
      refreshToken: 'rt-reg-123',
      expiresInSeconds: 900,
      user: {
        id: 22,
        email: 'minhanh@example.com',
        fullName: 'Nguyễn Minh Anh',
        phone: '0901234567',
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    renderRegister()
    fillStepOneForm()
    fireEvent.click(screen.getByRole('button', { name: 'Gửi mã OTP xác thực' }))

    await waitFor(() => {
      expect(screen.getByLabelText(/Mã OTP/i)).toBeTruthy()
    })

    fireEvent.change(screen.getByLabelText(/Mã OTP/i), { target: { value: '123456' } })
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận & Tạo tài khoản' }))

    await waitFor(() => {
      expect(screen.getByText('Profile Screen')).toBeTruthy()
    })

    expect(verifySpy).toHaveBeenCalledWith({
      email: 'minhanh@example.com',
      otp: '123456',
    })
    expect(useAuthStore.getState().accessToken).toBe('jwt-reg-123')
    expect(useAuthStore.getState().user?.email).toBe('minhanh@example.com')
  })

  it('supports resend OTP after cooldown expires and allows returning to Step 1 preserving fields', async () => {
    vi.useFakeTimers()

    vi.spyOn(authApi, 'register').mockResolvedValueOnce({
      email: 'minhanh@example.com',
      expiresInSeconds: 300,
      resendCooldownSeconds: 2,
    })
    const resendSpy = vi.spyOn(authApi, 'resendRegistrationOtp').mockResolvedValueOnce({
      email: 'minhanh@example.com',
      expiresInSeconds: 300,
      resendCooldownSeconds: 45,
    })

    renderRegister()
    fillStepOneForm({ fullName: 'Minh Anh', email: 'minhanh@example.com', phone: '0909998888' })

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Gửi mã OTP xác thực' }))
    })

    expect(screen.getByRole('button', { name: 'Gửi lại mã OTP (2s)' })).toBeTruthy()

    await act(async () => {
      vi.advanceTimersByTime(2000)
    })

    const resendBtn = screen.getByRole('button', { name: 'Gửi lại mã OTP' }) as HTMLButtonElement
    expect(resendBtn.disabled).toBe(false)

    await act(async () => {
      fireEvent.click(resendBtn)
    })

    expect(resendSpy).toHaveBeenCalledWith({ email: 'minhanh@example.com' })
    expect(screen.getByRole('status').textContent).toContain('Đã gửi lại mã OTP')
    expect(screen.getByRole('button', { name: 'Gửi lại mã OTP (45s)' })).toBeTruthy()

    fireEvent.change(screen.getByLabelText(/Mã OTP/i), { target: { value: '999999' } })
    fireEvent.click(screen.getByRole('button', { name: 'Đổi email / quay lại' }))

    const fullNameInput = screen.getByLabelText('Họ và tên') as HTMLInputElement
    const emailInput = screen.getByLabelText('Email') as HTMLInputElement
    const phoneInput = screen.getByLabelText('Số điện thoại (tùy chọn)') as HTMLInputElement

    expect(fullNameInput.value).toBe('Minh Anh')
    expect(emailInput.value).toBe('minhanh@example.com')
    expect(phoneInput.value).toBe('0909998888')
  })
})
