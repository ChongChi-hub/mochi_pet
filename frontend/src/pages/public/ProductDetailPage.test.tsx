import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { cartApi } from '../../lib/cartApi'
import { catalogApi } from '../../lib/catalogApi'
import { useAuthStore } from '../../stores/authStore'
import type { ProductDetailResponse } from '../../types/catalog'
import type { CartResponse } from '../../types/commerce'
import { ProductDetailPage } from './ProductDetailPage'

const DUPLICATE_URL = 'https://cdn.example.com/same-image.jpg'

const SAMPLE_DETAIL: ProductDetailResponse = {
  id: 101,
  name: 'Hạt Royal Canin Puppy',
  slug: 'hat-royal-canin-puppy',
  description: 'Dinh dưỡng cân bằng',
  categoryId: 1,
  categoryName: 'Thức ăn cho chó',
  categorySlug: 'thuc-an-cho-cho',
  brandId: 10,
  brandName: 'Royal Canin',
  brandLogoUrl: null,
  targetSpecies: 'DOG',
  targetAgeGroup: 'PUPPY_KITTEN',
  isConsumable: true,
  allergenTags: [],
  ingredients: 'Thịt gà',
  minPrice: 280000,
  maxPrice: 280000,
  variants: [{ id: 1001, sku: 'RC-PUP-1KG', name: 'Gói 1kg', price: 280000, stockQty: 10 }],
  images: [
    { id: 11, url: DUPLICATE_URL, sortOrder: 0 },
    { id: 12, url: DUPLICATE_URL, sortOrder: 1 },
  ],
  createdAt: '2026-12-18T00:00:00Z',
}

const SAMPLE_CART: CartResponse = {
  items: [
    {
      id: 1,
      variantId: 1001,
      productId: 101,
      productName: 'Hạt Royal Canin Puppy',
      productSlug: 'hat-royal-canin-puppy',
      variantName: 'Gói 1kg',
      sku: 'RC-PUP-1KG',
      unitPrice: 280000,
      quantity: 2,
      stockQty: 10,
      lineTotal: 560000,
      imageUrl: DUPLICATE_URL,
      available: true,
    },
  ],
  totalQuantity: 2,
  subtotal: 560000,
}

function setRole(role: 'CUSTOMER' | 'ADMIN' | 'SALES') {
  useAuthStore.getState().setAuth({
    accessToken: `jwt-${role}`,
    refreshToken: `rt-${role}`,
    expiresInSeconds: 900,
    user: {
      id: 10,
      email: `${role.toLowerCase()}@petcare.local`,
      fullName: 'Người dùng thử nghiệm',
      phone: '0901234567',
      avatarUrl: null,
      role,
      status: 'ACTIVE',
    },
  })
}

function renderProductDetailPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return {
    client,
    ...render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={['/products/hat-royal-canin-puppy']}>
          <Routes>
            <Route path="/products/:slug" element={<ProductDetailPage />} />
            <Route path="/cart" element={<div>Trang giỏ hàng</div>} />
            <Route path="/login" element={<div>Trang đăng nhập</div>} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    ),
  }
}

describe('ProductDetailPage', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('tracks active thumbnail by image ID so duplicate URLs do not highlight multiple thumbnails', async () => {
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValueOnce(SAMPLE_DETAIL)

    renderProductDetailPage()
    await screen.findByRole('heading', { name: 'Hạt Royal Canin Puppy' })

    const thumb1 = screen.getByAltText('Hạt Royal Canin Puppy - ảnh 1').closest('button')!
    const thumb2 = screen.getByAltText('Hạt Royal Canin Puppy - ảnh 2').closest('button')!

    expect(thumb1.className).toContain('border-[var(--color-primary)]')
    expect(thumb2.className).not.toContain('border-[var(--color-primary)]')

    fireEvent.click(thumb2)

    expect(thumb1.className).not.toContain('border-[var(--color-primary)]')
    expect(thumb2.className).toContain('border-[var(--color-primary)]')
  })

  it('prompts unauthenticated visitor to log in before adding to cart', async () => {
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValueOnce(SAMPLE_DETAIL)

    renderProductDetailPage()
    await screen.findByRole('heading', { name: 'Hạt Royal Canin Puppy' })

    const loginLink = screen.getByRole('link', { name: /Đăng nhập/i })
    expect(loginLink.getAttribute('href')).toBe('/login')
    expect(screen.queryByRole('button', { name: /Thêm vào giỏ hàng/i })).toBeNull()
  })

  it('disables add-to-cart for non-CUSTOMER roles with explanatory note', async () => {
    setRole('ADMIN')
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValueOnce(SAMPLE_DETAIL)

    renderProductDetailPage()
    await screen.findByRole('heading', { name: 'Hạt Royal Canin Puppy' })

    expect(screen.getByText(/Chỉ tài khoản khách hàng mới có thể đặt mua/i)).toBeTruthy()
    const addBtn = screen.getByRole('button', { name: /Thêm vào giỏ hàng/i }) as HTMLButtonElement
    expect(addBtn.disabled).toBe(true)
  })

  it('allows CUSTOMER to pick quantity, add to cart, invalidate cart query, and link to /cart', async () => {
    setRole('CUSTOMER')
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValueOnce(SAMPLE_DETAIL)
    const addSpy = vi.spyOn(cartApi, 'addItem').mockResolvedValueOnce(SAMPLE_CART)

    const { client } = renderProductDetailPage()
    const invalidateSpy = vi.spyOn(client, 'invalidateQueries')

    await screen.findByRole('heading', { name: 'Hạt Royal Canin Puppy' })

    fireEvent.click(screen.getByRole('button', { name: /Tăng số lượng/i }))
    fireEvent.click(screen.getByRole('button', { name: /Thêm vào giỏ hàng/i }))

    await waitFor(() => {
      expect(addSpy).toHaveBeenCalledWith({ variantId: 1001, quantity: 2 })
    })
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['cart'] })
    const cartLink = await screen.findByRole('link', { name: /Xem giỏ hàng/i })
    expect(cartLink.getAttribute('href')).toBe('/cart')
  })

  it('shows Vietnamese out-of-stock alert when addItem returns 409 OUT_OF_STOCK', async () => {
    setRole('CUSTOMER')
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValueOnce(SAMPLE_DETAIL)

    const config = {} as InternalAxiosRequestConfig
    const response: AxiosResponse = {
      status: 409,
      statusText: 'Conflict',
      headers: {},
      config,
      data: {
        success: false,
        error: { code: 'OUT_OF_STOCK', message: 'Insufficient stock', details: [] },
      },
    }
    const err = new AxiosError('Conflict', '409', config, null, response)
    vi.spyOn(cartApi, 'addItem').mockRejectedValueOnce(err)

    renderProductDetailPage()
    await screen.findByRole('heading', { name: 'Hạt Royal Canin Puppy' })

    fireEvent.click(screen.getByRole('button', { name: /Thêm vào giỏ hàng/i }))

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toMatch(/không đủ|tồn kho|hết hàng/i)
  })

  it('displays default 5.0 stars when unreviewed and submits customer star rating', async () => {
    setRole('CUSTOMER')
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValue({
      ...SAMPLE_DETAIL,
      averageRating: 5.0,
      reviewCount: 0,
    })
    vi.spyOn(catalogApi, 'getProductReviews').mockResolvedValueOnce({
      averageRating: 5.0,
      reviewCount: 0,
      ratingCounts: { '5': 0, '4': 0, '3': 0, '2': 0, '1': 0 },
      reviews: [],
    })
    const submitSpy = vi.spyOn(catalogApi, 'submitProductReview').mockResolvedValueOnce({
      averageRating: 1.0,
      reviewCount: 1,
      ratingCounts: { '5': 0, '4': 0, '3': 0, '2': 0, '1': 1 },
      reviews: [
        {
          id: 99,
          customerName: 'Khách hàng',
          rating: 1,
          comment: 'Bé không ăn',
          verifiedPurchase: false,
          mine: true,
          createdAt: '2026-12-24T06:15:00Z',
          updatedAt: '2026-12-24T06:15:00Z',
        },
      ],
    })

    renderProductDetailPage()
    await screen.findByRole('heading', { name: 'Hạt Royal Canin Puppy' })
    expect(screen.getByText('Chưa có đánh giá')).toBeTruthy()
    expect(screen.getAllByText('5.0').length).toBeGreaterThanOrEqual(1)

    fireEvent.click(screen.getByRole('button', { name: 'Chọn 1 sao' }))
    fireEvent.change(
      screen.getByPlaceholderText(/Chia sẻ trải nghiệm thực tế của bé cưng/i),
      { target: { value: 'Bé không ăn' } },
    )
    fireEvent.click(screen.getByRole('button', { name: 'Gửi đánh giá' }))

    await waitFor(() => {
      expect(submitSpy).toHaveBeenCalledWith('hat-royal-canin-puppy', {
        rating: 1,
        comment: 'Bé không ăn',
      })
    })
    expect(await screen.findByText('Đã lưu đánh giá của bạn cho sản phẩm.')).toBeTruthy()
    expect(screen.getAllByText('1.0').length).toBeGreaterThanOrEqual(1)
  })

  it('allows ADMIN to reply directly to a customer review on ProductDetailPage', async () => {
    setRole('ADMIN')
    vi.spyOn(catalogApi, 'getProductBySlug').mockResolvedValue({
      ...SAMPLE_DETAIL,
      averageRating: 1.0,
      reviewCount: 1,
    })
    vi.spyOn(catalogApi, 'getProductReviews').mockResolvedValue({
      averageRating: 1.0,
      reviewCount: 1,
      ratingCounts: { '5': 0, '4': 0, '3': 0, '2': 0, '1': 1 },
      reviews: [
        {
          id: 55,
          customerName: 'Đào Trọng Trí',
          rating: 1,
          comment: 'Tệ',
          verifiedPurchase: false,
          mine: false,
          adminReply: null,
          adminReplyAuthorName: null,
          adminRepliedAt: null,
          createdAt: '2026-12-24T06:26:00Z',
          updatedAt: '2026-12-24T06:26:00Z',
        },
      ],
    })
    const replySpy = vi.spyOn(catalogApi, 'replyToProductReview').mockResolvedValueOnce({
      id: 55,
      productId: 101,
      productName: 'Hạt Royal Canin Puppy',
      productSlug: 'hat-royal-canin-puppy',
      customerName: 'Đào Trọng Trí',
      rating: 1,
      comment: 'Tệ',
      verifiedPurchase: false,
      adminReply: 'Mochi Pet xin lỗi và sẽ đổi mới sản phẩm cho bạn ạ.',
      adminReplyAuthorName: 'System Admin',
      adminRepliedAt: '2026-12-24T06:30:00Z',
      createdAt: '2026-12-24T06:26:00Z',
      updatedAt: '2026-12-24T06:26:00Z',
    })

    renderProductDetailPage()
    await screen.findByText('Đào Trọng Trí')

    fireEvent.click(screen.getByRole('button', { name: 'Phản hồi đánh giá' }))
    fireEvent.change(
      screen.getByPlaceholderText(/Nhập nội dung phản hồi tới khách hàng/i),
      { target: { value: 'Mochi Pet xin lỗi và sẽ đổi mới sản phẩm cho bạn ạ.' } },
    )
    fireEvent.click(screen.getByRole('button', { name: 'Gửi phản hồi' }))

    await waitFor(() => {
      expect(replySpy).toHaveBeenCalledWith(55, {
        reply: 'Mochi Pet xin lỗi và sẽ đổi mới sản phẩm cho bạn ạ.',
      })
    })
  })
})
