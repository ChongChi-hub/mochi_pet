import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { catalogApi } from '../lib/catalogApi'
import type { ProductDetailResponse } from '../types/catalog'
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

function renderProductDetailPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/products/hat-royal-canin-puppy']}>
        <Routes>
          <Route path="/products/:slug" element={<ProductDetailPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('ProductDetailPage', () => {
  afterEach(() => {
    cleanup()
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
})
