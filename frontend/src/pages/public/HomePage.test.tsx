import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { branchApi } from '../../lib/branchApi'
import { catalogApi } from '../../lib/catalogApi'
import { voucherApi } from '../../lib/voucherApi'
import { SeasonalProvider } from '../../themes/SeasonalContext'
import { HomePage } from './HomePage'

function renderHomePage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <SeasonalProvider>
        <MemoryRouter>
          <HomePage />
        </MemoryRouter>
      </SeasonalProvider>
    </QueryClientProvider>,
  )
}

describe('HomePage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders commercial pet shop overview without developer jargon and displays live products, vouchers, and branches', async () => {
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

    vi.spyOn(catalogApi, 'listProducts').mockResolvedValueOnce({
      items: [
        {
          id: 1,
          name: 'Hạt Royal Canin Poodle',
          slug: 'hat-royal-canin-poodle',
          categoryId: 1,
          categoryName: 'Thức ăn cho chó',
          categorySlug: 'thuc-an-cho-cho',
          brandId: 1,
          brandName: 'Royal Canin',
          targetSpecies: 'DOG',
          targetAgeGroup: 'ADULT',
          isConsumable: true,
          allergenTags: [],
          minPrice: 280000,
          maxPrice: 280000,
          totalStock: 12,
          thumbnailUrl: null,
          variants: [{ id: 101, sku: 'RC-PD-1KG', name: '1kg', price: 280000, stockQty: 12 }],
          images: [],
          createdAt: '2026-12-01T00:00:00Z',
        },
      ],
      meta: { page: 0, size: 4, total: 1 },
    })

    vi.spyOn(voucherApi, 'listAvailableVouchers').mockResolvedValueOnce([
      {
        id: 10,
        code: 'MOCHI10',
        name: 'Giảm 10%',
        description: null,
        discountType: 'PERCENT',
        discountValue: 10,
        maxDiscountAmount: 50000,
        minOrderAmount: 0,
        usageLimit: 20,
        usedCount: 2,
        remainingCount: 18,
        startsAt: '2026-12-01T00:00:00Z',
        endsAt: '2026-12-31T23:59:59Z',
        isActive: true,
        createdAt: '2026-12-01T00:00:00Z',
        updatedAt: '2026-12-01T00:00:00Z',
      },
    ])

    vi.spyOn(branchApi, 'listPublicBranches').mockResolvedValueOnce([
      {
        id: 1,
        name: 'Mochi Pet Cơ sở chính',
        isHeadquarters: true,
        address: '123 Nguyễn Huệ, Quận 1, TP.HCM',
        phone: '02838221100',
        latitude: 10.7769,
        longitude: 106.7009,
        isActive: true,
        createdAt: '2026-12-01T00:00:00Z',
        updatedAt: '2026-12-01T00:00:00Z',
      },
    ])

    const { container } = renderHomePage()

    expect(await screen.findByText('Hạt Royal Canin Poodle')).toBeTruthy()
    expect(await screen.findByText('MOCHI10')).toBeTruthy()
    expect(await screen.findByText('Mochi Pet Cơ sở chính')).toBeTruthy()
    expect(screen.getByText('Mọi tiện ích cho thú cưng trên một nền tảng')).toBeTruthy()
    expect(screen.getByText('Bản đồ giao hàng & Shipper trực tiếp')).toBeTruthy()

    const pageText = container.textContent ?? ''
    expect(pageText).not.toMatch(/PostgreSQL|Sprint|Spring Boot|Foundation & Auth|AI RAG/i)

    // Hero spotlight slider advances to next slide
    expect(screen.getByText(/Spa & Grooming 5 bước/i)).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /Ảnh tiếp theo/i }))
    expect(screen.getByText(/Đặt lịch 1 phút/i)).toBeTruthy()

    // Voucher copy button shows feedback
    fireEvent.click(screen.getByRole('button', { name: /Sao chép/i }))
    expect(screen.getByText(/Đã chép/i)).toBeTruthy()

    // Species filter tab filters featured products
    fireEvent.click(screen.getByRole('tab', { name: /Mèo/i }))
    expect(screen.queryByText('Hạt Royal Canin Poodle')).toBeNull()
    fireEvent.click(screen.getByRole('tab', { name: /Chó/i }))
    expect(screen.getByText('Hạt Royal Canin Poodle')).toBeTruthy()

    // Popular 12-category icon grid links to category filter
    expect(screen.getByText('Danh mục phổ biến')).toBeTruthy()
    expect(screen.getByRole('link', { name: 'Thẻ Tên' }).getAttribute('href')).toBe(
      '/products?category=the-ten',
    )
    expect(screen.getByRole('link', { name: 'Cát Vệ Sinh' }).getAttribute('href')).toBe(
      '/products?category=cat-ve-sinh',
    )
  })
})
