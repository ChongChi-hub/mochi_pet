import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { authApi } from '../lib/api'
import { useAuthStore } from '../stores/authStore'
import { LoginPage } from './LoginPage'

function renderLogin(initialEntry: string | { pathname: string; state?: unknown } = '/login') {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/" element={<div>Home Screen</div>} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/profile" element={<div>Profile Screen</div>} />
          <Route path="/admin/users" element={<div>Admin Users Screen</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('LoginPage', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('renders logo.png and status message from route state', () => {
    renderLogin({
      pathname: '/login',
      state: { statusMessage: 'Đổi mật khẩu thành công. Vui lòng đăng nhập lại.' },
    })

    const logo = screen.getByAltText('Logo PetCare Hub') as HTMLImageElement
    expect(logo.getAttribute('src')).toBe('/logo.png')
    expect(screen.getByRole('status').textContent).toContain('Đổi mật khẩu thành công')
  })

  it('redirects already-authenticated users to /', () => {
    useAuthStore.getState().setAuth({
      accessToken: 'tok',
      refreshToken: 'ref',
      expiresInSeconds: 900,
      user: {
        id: 1,
        email: 'user@petcare.local',
        fullName: 'User',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    renderLogin('/login')
    expect(screen.getByText('Home Screen')).toBeTruthy()
  })

  it('submits credentials, persists authStore, and navigates by role', async () => {
    const loginSpy = vi.spyOn(authApi, 'login').mockResolvedValueOnce({
      accessToken: 'jwt-123',
      refreshToken: 'rt-123',
      expiresInSeconds: 900,
      user: {
        id: 5,
        email: 'customer@petcare.local',
        fullName: 'Khách Hàng',
        phone: '0901234567',
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    renderLogin('/login')

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: '  customer@petcare.local  ' },
    })
    fireEvent.change(screen.getByLabelText('Mật khẩu'), {
      target: { value: 'SecurePass123!' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Đăng nhập' }))

    await waitFor(() => {
      expect(screen.getByText('Profile Screen')).toBeTruthy()
    })
    expect(loginSpy).toHaveBeenCalledWith({
      email: 'customer@petcare.local',
      password: 'SecurePass123!',
    })
    expect(useAuthStore.getState().accessToken).toBe('jwt-123')
  })
})
