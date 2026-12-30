import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { wishlistApi } from '../../lib/wishlistApi'
import { useAuthStore } from '../../stores/authStore'
import type { ProductSummaryResponse } from '../../types/catalog'
import { WishlistPage } from './WishlistPage'

const SAMPLE_WISHLIST_PRODUCT: ProductSummaryResponse = {
  id: 88,
  name: 'Pate Cá Ngừ Mochi Wishlist',
  slug: 'pate-ca-ngu-mochi-wishlist',
  categoryId: 1,
  categoryName: 'Pate',
  categorySlug: 'pate',
  brandId: 6,
  brandName: 'Mochi Pet Studio',
  targetSpecies: 'CAT',
  targetAgeGroup: 'ADULT',
  isConsumable: true,
  allergenTags: [],
  minPrice: 45000,
  maxPrice: 45000,
  totalStock: 20,
  averageRating: 5.0,
  reviewCount: 2,
  thumbnailUrl: null,
  variants: [{ id: 1, sku: 'PATE-88', name: 'Lon 400g', price: 45000, stockQty: 20 }],
  images: [],
  createdAt: '2026-12-30T00:00:00Z',
}

function renderWishlistPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <WishlistPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('WishlistPage', () => {
  afterEach(() => {
    cleanup()
    if (typeof window.localStorage?.removeItem === 'function') {
      window.localStorage.removeItem('mochipet_guest_wishlist_v1')
    }
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('loads and removes customer wishlist items via API', async () => {
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-customer',
      refreshToken: 'rt-customer',
      expiresInSeconds: 900,
      user: {
        id: 12,
        email: 'cust@mochipet.local',
        fullName: 'Khách Mochi',
        phone: '0913444251',
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    vi.spyOn(wishlistApi, 'listWishlistIds').mockResolvedValue([88])
    vi.spyOn(wishlistApi, 'listWishlist').mockResolvedValueOnce([SAMPLE_WISHLIST_PRODUCT])
    const toggleSpy = vi.spyOn(wishlistApi, 'toggleProduct').mockResolvedValueOnce({
      wishlisted: false,
      productIds: [],
    })

    renderWishlistPage()

    expect(await screen.findByText('Pate Cá Ngừ Mochi Wishlist')).toBeTruthy()
    expect(screen.getByText(/Bạn đang lưu 1 sản phẩm yêu thích/i)).toBeTruthy()

    fireEvent.click(
      screen.getByRole('button', { name: /Bỏ Pate Cá Ngừ Mochi Wishlist khỏi yêu thích/i }),
    )

    await waitFor(() => {
      expect(toggleSpy).toHaveBeenCalledWith(88)
    })
  })
})
