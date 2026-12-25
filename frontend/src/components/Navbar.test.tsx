import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cartApi } from '../lib/cartApi'
import { navigationApi } from '../lib/navigationApi'
import { notificationApi } from '../lib/notificationApi'
import { useAuthStore } from '../stores/authStore'
import { SeasonalProvider } from '../themes/SeasonalContext'
import type { UserRole } from '../types/auth'
import type { NavigationBadgesResponse } from '../types/navigation'
import { Navbar } from './Navbar'

const SAMPLE_BADGES: NavigationBadgesResponse = {
  adminOrders: 4,
  adminBookings: 2,
  adminInventory: 5,
  adminSupport: 3,
  staffBookings: 6,
  shipperOrders: 7,
  customerOrders: 2,
  customerBookings: 1,
  customerSupport: 1,
  unreadNotifications: 3,
}

function setRoleAuth(role: UserRole) {
  useAuthStore.getState().setAuth({
    accessToken: `jwt-${role.toLowerCase()}`,
    refreshToken: `rt-${role.toLowerCase()}`,
    expiresInSeconds: 900,
    user: {
      id: 99,
      email: `${role.toLowerCase()}@mochipet.local`,
      fullName: `Tài khoản ${role}`,
      phone: '0901234567',
      avatarUrl: null,
      role,
      status: 'ACTIVE',
    },
  })
}

function renderNavbar() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  vi.spyOn(notificationApi, 'listNotifications').mockResolvedValue({
    items: [],
    meta: { page: 0, size: 20, total: 0 },
  })
  vi.spyOn(notificationApi, 'getUnreadCount').mockResolvedValue({ unreadCount: 0 })

  return render(
    <QueryClientProvider client={client}>
      <SeasonalProvider>
        <MemoryRouter>
          <Navbar />
        </MemoryRouter>
      </SeasonalProvider>
    </QueryClientProvider>,
  )
}

describe('Navbar role badges', () => {
  beforeEach(() => {
    Object.defineProperty(window, 'matchMedia', {
      configurable: true,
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
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('renders only shipper links and shipperOrders badge for SHIPPER role', async () => {
    setRoleAuth('SHIPPER')
    vi.spyOn(navigationApi, 'getBadges').mockResolvedValueOnce(SAMPLE_BADGES)

    renderNavbar()

    expect(await screen.findByLabelText('Đơn giao hàng: 7')).toBeTruthy()
    expect(screen.getByLabelText('Đơn giao hàng: 7').textContent).toBe('7')
    expect(screen.queryByRole('link', { name: 'Trang chủ' })).toBeNull()
    expect(screen.queryByRole('link', { name: 'Cửa hàng' })).toBeNull()
    expect(screen.queryByRole('link', { name: 'Dịch vụ Spa' })).toBeNull()
  })

  it('renders only Groomer links and staffBookings badge for GROOMER role', async () => {
    setRoleAuth('GROOMER')
    vi.spyOn(navigationApi, 'getBadges').mockResolvedValueOnce(SAMPLE_BADGES)

    renderNavbar()

    expect(await screen.findByLabelText('Lịch Groomer: 6')).toBeTruthy()
    expect(screen.queryByRole('link', { name: 'Trang chủ' })).toBeNull()
    expect(screen.queryByRole('link', { name: 'Cửa hàng' })).toBeNull()
  })

  it('renders POS counter navigation without storefront links for SALES role', async () => {
    setRoleAuth('SALES')
    vi.spyOn(navigationApi, 'getBadges').mockResolvedValueOnce(SAMPLE_BADGES)

    renderNavbar()

    expect(await screen.findByLabelText('Đơn hàng cần xử lý: 4')).toBeTruthy()
    expect(screen.getByRole('link', { name: 'Bán tại quầy' })).toBeTruthy()
    expect(screen.getByLabelText('Lịch đặt Spa: 2')).toBeTruthy()
    expect(screen.queryByRole('link', { name: 'Trang chủ' })).toBeNull()
    expect(screen.queryByRole('link', { name: 'Cửa hàng' })).toBeNull()
  })

  it('renders customerOrders and customerBookings badges for CUSTOMER role', async () => {
    setRoleAuth('CUSTOMER')
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce({
      items: [],
      totalQuantity: 0,
      subtotal: 0,
    })
    vi.spyOn(navigationApi, 'getBadges').mockResolvedValueOnce(SAMPLE_BADGES)

    renderNavbar()

    expect(await screen.findByLabelText('Đơn hàng: 2')).toBeTruthy()
    expect(screen.getByLabelText('Lịch Spa: 1')).toBeTruthy()
    expect(screen.queryByText('CUSTOMER')).toBeNull()
  })

  it('renders grouped dropdown badges and reveals item badges on click for ADMIN role', async () => {
    setRoleAuth('ADMIN')
    vi.spyOn(navigationApi, 'getBadges').mockResolvedValueOnce(SAMPLE_BADGES)

    renderNavbar()

    expect(await screen.findByLabelText('Bán hàng & Kho: 16')).toBeTruthy()
    expect(screen.getByLabelText('Spa & Dịch vụ: 8')).toBeTruthy()
    expect(screen.getByLabelText('Quản trị CSKH: 3')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Bán hàng & Kho/i }))
    expect(screen.getByLabelText('Tồn kho cảnh báo: 5')).toBeTruthy()
    expect(screen.getByLabelText('Đơn hàng cần xử lý: 4')).toBeTruthy()
    expect(screen.getByLabelText('Đơn giao hàng: 7')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Spa & Dịch vụ/i }))
    expect(screen.getByLabelText('Lịch đặt Spa: 2')).toBeTruthy()
    expect(screen.getByLabelText('Lịch Groomer: 6')).toBeTruthy()
  })
})
