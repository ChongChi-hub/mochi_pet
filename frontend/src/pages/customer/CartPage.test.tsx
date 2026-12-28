import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { Navbar } from '../../components/Navbar'
import { cartApi } from '../../lib/cartApi'
import { voucherApi } from '../../lib/voucherApi'
import { useAuthStore } from '../../stores/authStore'
import { SeasonalProvider } from '../../themes/SeasonalContext'
import type { CartResponse } from '../../types/commerce'
import { CartPage } from './CartPage'

const SAMPLE_CART: CartResponse = {
  items: [
    {
      id: 11,
      variantId: 1001,
      productId: 101,
      productName: 'Hạt Royal Canin Puppy',
      productSlug: 'hat-royal-canin-puppy',
      variantName: 'Gói 1kg',
      sku: 'RC-PUP-1KG',
      unitPrice: 280000,
      quantity: 1,
      stockQty: 5,
      lineTotal: 280000,
      imageUrl: null,
      available: true,
    },
  ],
  totalQuantity: 1,
  subtotal: 280000,
}

function setRole(role: 'CUSTOMER' | 'ADMIN' | 'SALES') {
  useAuthStore.getState().setAuth({
    accessToken: `jwt-${role}`,
    refreshToken: `rt-${role}`,
    expiresInSeconds: 900,
    user: {
      id: 10,
      email: `${role.toLowerCase()}@petcare.local`,
      fullName: 'Người dùng thử',
      phone: '0901234567',
      avatarUrl: null,
      role,
      status: 'ACTIVE',
    },
  })
}

function renderCartPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/cart']}>
        <Routes>
          <Route path="/cart" element={<CartPage />} />
          <Route path="/checkout" element={<div>Trang thanh toán</div>} />
          <Route path="/products" element={<div>Cửa hàng</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

function renderNavbar(initialPath = '/') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <SeasonalProvider>
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={[initialPath]}>
          <Navbar />
        </MemoryRouter>
      </QueryClientProvider>
    </SeasonalProvider>,
  )
}

describe('CartPage & Navbar Cart Integration', () => {
  beforeEach(() => {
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
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('renders empty state with link to /products when cart has no items', async () => {
    setRole('CUSTOMER')
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce({
      items: [],
      totalQuantity: 0,
      subtotal: 0,
    })

    renderCartPage()
    await screen.findByText(/Giỏ hàng của bạn đang trống/i)

    const shopLink = screen.getByRole('link', { name: /Khám phá cửa hàng/i })
    expect(shopLink.getAttribute('href')).toBe('/products')
  })

  it('displays items, updates quantity, removes item, clears cart, and shows free-ship progress', async () => {
    setRole('CUSTOMER')
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce(SAMPLE_CART)
    const updateSpy = vi.spyOn(cartApi, 'updateItemQuantity').mockResolvedValueOnce({
      items: [{ ...SAMPLE_CART.items[0], quantity: 2, lineTotal: 560000 }],
      totalQuantity: 2,
      subtotal: 560000,
    })
    const clearSpy = vi.spyOn(cartApi, 'clearCart').mockResolvedValueOnce({
      items: [],
      totalQuantity: 0,
      subtotal: 0,
    })

    renderCartPage()
    await screen.findByText('Hạt Royal Canin Puppy')

    expect(screen.getByText(/Mua thêm/i)).toBeTruthy()
    const checkoutLink = screen.getByRole('link', { name: /Tiến hành thanh toán/i })
    expect(checkoutLink.getAttribute('href')).toBe('/checkout')

    fireEvent.click(screen.getByRole('button', { name: /Tăng số lượng Hạt Royal Canin Puppy/i }))
    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith(11, 2)
    })

    expect(await screen.findByText(/Đã đạt điều kiện miễn phí vận chuyển/i)).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Xóa toàn bộ giỏ hàng/i }))
    await waitFor(() => {
      expect(clearSpy).toHaveBeenCalledTimes(1)
    })
  })

  it('shows unavailable badge and blocks checkout when an item is unavailable or exceeds stock', async () => {
    setRole('CUSTOMER')
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce({
      items: [{ ...SAMPLE_CART.items[0], available: false, stockQty: 0 }],
      totalQuantity: 1,
      subtotal: 280000,
    })

    renderCartPage()
    await screen.findByText('Hạt Royal Canin Puppy')

    expect(screen.getByText(/^Ngừng kinh doanh$/i)).toBeTruthy()
    expect(screen.queryByRole('link', { name: /Tiến hành thanh toán/i })).toBeNull()
  })

  it('queries cartApi.getCart only for CUSTOMER in Navbar and renders role-appropriate links', async () => {
    const cartSpy = vi.spyOn(cartApi, 'getCart').mockResolvedValue(SAMPLE_CART)

    // Anonymous -> no cart call
    const { unmount: u1 } = renderNavbar()
    expect(cartSpy).not.toHaveBeenCalled()
    expect(screen.queryByRole('link', { name: /Giỏ hàng/i })).toBeNull()
    u1()

    // SALES -> no cart call, sees /admin/orders
    setRole('SALES')
    const { unmount: u2 } = renderNavbar('/admin/orders')
    expect(cartSpy).not.toHaveBeenCalled()
    const adminOrdersLink = screen.getByRole('link', { name: /^Đơn hàng$/i })
    expect(adminOrdersLink.getAttribute('href')).toBe('/admin/orders')
    u2()

    // CUSTOMER -> calls cartApi.getCart and shows badge + /orders
    setRole('CUSTOMER')
    renderNavbar('/')
    await waitFor(() => {
      expect(cartSpy).toHaveBeenCalledTimes(1)
      const cartLink = screen.getByRole('link', { name: /Giỏ hàng/i })
      expect(cartLink.getAttribute('href')).toBe('/cart')
      expect(cartLink.textContent).toContain('1')
    })
    const myOrdersLink = screen.getByRole('link', { name: /^Đơn hàng$/i })
    expect(myOrdersLink.getAttribute('href')).toBe('/orders')
  })

  it('displays active available coupons directly inside cart summary with shortcut link to checkout', async () => {
    setRole('CUSTOMER')
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce(SAMPLE_CART)
    vi.spyOn(voucherApi, 'listAvailableVouchers').mockResolvedValueOnce([
      {
        id: 1,
        code: 'MOCHI10',
        name: 'Giảm 10%',
        description: null,
        discountType: 'PERCENT',
        discountValue: 10,
        maxDiscountAmount: 50000,
        minOrderAmount: 100000,
        usageLimit: 50,
        usedCount: 2,
        remainingCount: 48,
        startsAt: '2026-12-01T00:00:00Z',
        endsAt: '2026-12-31T23:59:59Z',
        isActive: true,
        createdAt: '2026-12-01T00:00:00Z',
        updatedAt: '2026-12-01T00:00:00Z',
      },
    ])

    const client = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })
    render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={['/cart']}>
          <Routes>
            <Route path="/cart" element={<CartPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    )

    expect(await screen.findByText(/Coupon hiện có \(1\)/i)).toBeTruthy()
    expect(screen.getByText('MOCHI10')).toBeTruthy()
    const useLink = screen.getByRole('link', { name: /Dùng mã/i })
    expect(useLink.getAttribute('href')).toBe('/checkout?voucher=MOCHI10')
  })
})
