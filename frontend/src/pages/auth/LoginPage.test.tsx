import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { authApi } from '../../lib/api'
import { Navbar } from '../../components/Navbar'
import { ProtectedRoute } from '../../components/ProtectedRoute'
import { WebSocketProvider } from '../../contexts/WebSocketContext'
import { useAuthStore } from '../../stores/authStore'
import { SeasonalProvider } from '../../themes/SeasonalContext'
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
          <Route path="/checkout" element={<div>Checkout Screen</div>} />
          <Route path="/admin/users" element={<div>Admin Users Screen</div>} />
          <Route path="/admin/dashboard" element={<div>Admin Dashboard Screen</div>} />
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

    const logo = screen.getByAltText('Logo Mochi Pet') as HTMLImageElement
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

  it('submits credentials, persists authStore, and navigates to / by default', async () => {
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
      expect(screen.getByText('Home Screen')).toBeTruthy()
    })
    expect(loginSpy).toHaveBeenCalledWith({
      email: 'customer@petcare.local',
      password: 'SecurePass123!',
    })
    expect(useAuthStore.getState().accessToken).toBe('jwt-123')
  })

  it('redirects CUSTOMER back to / instead of /admin/dashboard when fromPath is unauthorized', async () => {
    vi.spyOn(authApi, 'login').mockResolvedValueOnce({
      accessToken: 'jwt-cust',
      refreshToken: 'rt-cust',
      expiresInSeconds: 900,
      user: {
        id: 6,
        email: 'customer@petcare.local',
        fullName: 'Khách Hàng',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    renderLogin({
      pathname: '/login',
      state: { from: { pathname: '/admin/dashboard' } },
    })

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'customer@petcare.local' },
    })
    fireEvent.change(screen.getByLabelText('Mật khẩu'), {
      target: { value: 'SecurePass123!' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Đăng nhập' }))

    await waitFor(() => {
      expect(screen.getByText('Home Screen')).toBeTruthy()
    })
    expect(screen.queryByText('Admin Dashboard Screen')).toBeNull()
  })

  it('redirects back to authorized fromPath when CUSTOMER was bounced from /checkout', async () => {
    vi.spyOn(authApi, 'login').mockResolvedValueOnce({
      accessToken: 'jwt-cust',
      refreshToken: 'rt-cust',
      expiresInSeconds: 900,
      user: {
        id: 6,
        email: 'customer@petcare.local',
        fullName: 'Khách Hàng',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    renderLogin({
      pathname: '/login',
      state: { from: { pathname: '/checkout' } },
    })

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'customer@petcare.local' },
    })
    fireEvent.change(screen.getByLabelText('Mật khẩu'), {
      target: { value: 'SecurePass123!' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Đăng nhập' }))

    await waitFor(() => {
      expect(screen.getByText('Checkout Screen')).toBeTruthy()
    })
  })

  it('navigates to / when ADMIN logs out from /admin/dashboard and CUSTOMER logs in next', async () => {
    vi.spyOn(authApi, 'logout').mockResolvedValueOnce()
    vi.spyOn(authApi, 'login').mockResolvedValueOnce({
      accessToken: 'jwt-cust',
      refreshToken: 'rt-cust',
      expiresInSeconds: 900,
      user: {
        id: 9,
        email: 'customer@petcare.local',
        fullName: 'Đào Trọng Trí',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    useAuthStore.getState().setAuth({
      accessToken: 'jwt-admin',
      refreshToken: 'rt-admin',
      expiresInSeconds: 900,
      user: {
        id: 1,
        email: 'admin@petcare.local',
        fullName: 'Admin',
        phone: null,
        avatarUrl: null,
        role: 'ADMIN',
        status: 'ACTIVE',
      },
    })

    if (!window.matchMedia) {
      Object.defineProperty(window, 'matchMedia', {
        writable: true,
        value: vi.fn().mockImplementation((query: string) => ({
          matches: false,
          media: query,
          onchange: null,
          addListener: vi.fn(),
          removeListener: vi.fn(),
          addEventListener: vi.fn(),
          removeEventListener: vi.fn(),
          dispatchEvent: vi.fn(),
        })),
      })
    }

    const queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })

    render(
      <QueryClientProvider client={queryClient}>
        <SeasonalProvider>
          <WebSocketProvider>
            <MemoryRouter initialEntries={['/admin/dashboard']}>
              <Navbar />
              <Routes>
                <Route path="/" element={<div>Home Screen</div>} />
                <Route path="/login" element={<LoginPage />} />
                <Route
                  path="/admin/dashboard"
                  element={
                    <ProtectedRoute allowedRoles={['ADMIN']}>
                      <div>Admin Dashboard Screen</div>
                    </ProtectedRoute>
                  }
                />
              </Routes>
            </MemoryRouter>
          </WebSocketProvider>
        </SeasonalProvider>
      </QueryClientProvider>,
    )

    expect(screen.getByText('Admin Dashboard Screen')).toBeTruthy()

    fireEvent.click(screen.getAllByRole('button', { name: /Đăng xuất/i })[0])

    await waitFor(() => {
      expect(screen.getByLabelText('Email')).toBeTruthy()
    })

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'customer@petcare.local' },
    })
    fireEvent.change(screen.getByLabelText('Mật khẩu'), {
      target: { value: 'SecurePass123!' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Đăng nhập' }))

    await waitFor(() => {
      expect(screen.getByText('Home Screen')).toBeTruthy()
    })
    expect(screen.queryByText('Không có quyền truy cập')).toBeNull()
  })

  it('navigates to / when CUSTOMER logs out from /profile and logs back in', async () => {
    vi.spyOn(authApi, 'logout').mockResolvedValueOnce()
    vi.spyOn(authApi, 'login').mockResolvedValueOnce({
      accessToken: 'jwt-cust-2',
      refreshToken: 'rt-cust-2',
      expiresInSeconds: 900,
      user: {
        id: 9,
        email: 'customer@petcare.local',
        fullName: 'Đào Trọng Trí',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    useAuthStore.getState().setAuth({
      accessToken: 'jwt-cust-1',
      refreshToken: 'rt-cust-1',
      expiresInSeconds: 900,
      user: {
        id: 9,
        email: 'customer@petcare.local',
        fullName: 'Đào Trọng Trí',
        phone: null,
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    const queryClient = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })

    render(
      <QueryClientProvider client={queryClient}>
        <SeasonalProvider>
          <WebSocketProvider>
            <MemoryRouter initialEntries={['/profile']}>
              <Navbar />
              <Routes>
                <Route path="/" element={<div>Home Screen</div>} />
                <Route path="/login" element={<LoginPage />} />
                <Route
                  path="/profile"
                  element={
                    <ProtectedRoute>
                      <div>Profile Screen</div>
                    </ProtectedRoute>
                  }
                />
              </Routes>
            </MemoryRouter>
          </WebSocketProvider>
        </SeasonalProvider>
      </QueryClientProvider>,
    )

    expect(screen.getByText('Profile Screen')).toBeTruthy()

    fireEvent.click(screen.getAllByRole('button', { name: /Đăng xuất/i })[0])

    await waitFor(() => {
      expect(screen.getByLabelText('Email')).toBeTruthy()
    })

    fireEvent.change(screen.getByLabelText('Email'), {
      target: { value: 'customer@petcare.local' },
    })
    fireEvent.change(screen.getByLabelText('Mật khẩu'), {
      target: { value: 'SecurePass123!' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Đăng nhập' }))

    await waitFor(() => {
      expect(screen.getByText('Home Screen')).toBeTruthy()
    })
    expect(screen.queryByText('Profile Screen')).toBeNull()
  })
})
