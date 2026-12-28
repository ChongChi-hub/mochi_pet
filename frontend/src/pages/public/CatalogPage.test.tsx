import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { catalogApi } from '../../lib/catalogApi'
import { petApi } from '../../lib/petApi'
import { useAuthStore } from '../../stores/authStore'
import type { BrandResponse, CategoryResponse, ProductSummaryResponse } from '../../types/catalog'
import type { PetResponse } from '../../types/pet'
import { CatalogPage } from './CatalogPage'

const SAMPLE_CATEGORIES: CategoryResponse[] = [
  {
    id: 1,
    name: 'Thức ăn cho chó',
    slug: 'thuc-an-cho-cho',
    parentId: null,
    children: [
      {
        id: 2,
        name: 'Hạt khô cao cấp',
        slug: 'hat-kho-cao-cap',
        parentId: 1,
        children: [],
      },
    ],
  },
  {
    id: 3,
    name: 'Thức ăn cho mèo',
    slug: 'thuc-an-cho-meo',
    parentId: null,
    children: [],
  },
]

const SAMPLE_BRANDS: BrandResponse[] = [
  { id: 10, name: 'Royal Canin', logoUrl: null },
  { id: 11, name: 'Orijen', logoUrl: null },
]

const SAMPLE_PRODUCTS: ProductSummaryResponse[] = [
  {
    id: 101,
    name: 'Hạt Royal Canin Puppy Gà & Gạo',
    slug: 'hat-royal-canin-puppy-ga-gao',
    categoryId: 2,
    categoryName: 'Hạt khô cao cấp',
    categorySlug: 'hat-kho-cao-cap',
    brandId: 10,
    brandName: 'Royal Canin',
    targetSpecies: 'DOG',
    targetAgeGroup: 'PUPPY_KITTEN',
    isConsumable: true,
    allergenTags: ['CHICKEN', 'GRAIN'],
    minPrice: 280000,
    maxPrice: 520000,
    totalStock: 18,
    thumbnailUrl: 'https://cdn.example.com/rc-puppy.jpg',
    variants: [
      { id: 1001, sku: 'RC-PUP-1KG', name: 'Gói 1kg', price: 280000, stockQty: 10 },
      { id: 1002, sku: 'RC-PUP-2KG', name: 'Gói 2kg', price: 520000, stockQty: 8 },
    ],
    images: [{ id: 501, url: 'https://cdn.example.com/rc-puppy.jpg', sortOrder: 0 }],
    createdAt: '2026-12-18T00:00:00Z',
  },
  {
    id: 102,
    name: 'Pate Cá Ngừ Cho Mèo Trưởng Thành',
    slug: 'pate-ca-ngu-cho-meo-truong-thanh',
    categoryId: 3,
    categoryName: 'Thức ăn cho mèo',
    categorySlug: 'thuc-an-cho-meo',
    brandId: 11,
    brandName: 'Orijen',
    targetSpecies: 'CAT',
    targetAgeGroup: 'ADULT',
    isConsumable: true,
    allergenTags: ['FISH'],
    minPrice: 45000,
    maxPrice: 45000,
    totalStock: 0,
    thumbnailUrl: null,
    variants: [{ id: 1003, sku: 'OR-TUNA-85G', name: 'Lon 85g', price: 45000, stockQty: 0 }],
    images: [],
    createdAt: '2026-12-17T00:00:00Z',
  },
]

const SAMPLE_PETS: PetResponse[] = [
  {
    id: 11,
    ownerId: 2,
    name: 'Mochi',
    species: 'DOG',
    breed: 'Corgi',
    gender: 'FEMALE',
    birthDate: '2024-03-10',
    weightKg: 9.5,
    coatType: 'SHORT',
    allergenTags: ['CHICKEN', 'DAIRY'],
    allergies: 'Nhạy cảm đạm gà',
    healthNotes: null,
    avatarUrl: null,
    createdAt: '2026-12-18T00:00:00Z',
  },
]

function renderCatalogPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/products']}>
        <Routes>
          <Route path="/products" element={<CatalogPage />} />
          <Route path="/products/:slug" element={<div>Product Detail Route</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('CatalogPage', () => {
  beforeEach(() => {
    useAuthStore.getState().clearAuth()
    vi.spyOn(catalogApi, 'listCategories').mockResolvedValue(SAMPLE_CATEGORIES)
    vi.spyOn(catalogApi, 'listBrands').mockResolvedValue(SAMPLE_BRANDS)
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('shows loading state then renders products, categories, brands, and stock status', async () => {
    let resolveProducts!: (res: {
      items: ProductSummaryResponse[]
      meta: { page: number; size: number; total: number }
    }) => void
    vi.spyOn(catalogApi, 'listProducts').mockReturnValueOnce(
      new Promise((resolve) => {
        resolveProducts = resolve
      }),
    )
    const petSpy = vi.spyOn(petApi, 'listPets')

    renderCatalogPage()

    expect(screen.getByText(/Đang tải danh mục sản phẩm/i)).toBeTruthy()
    expect(petSpy).not.toHaveBeenCalled()

    resolveProducts({
      items: SAMPLE_PRODUCTS,
      meta: { page: 0, size: 12, total: 2 },
    })

    expect(await screen.findByText('Hạt Royal Canin Puppy Gà & Gạo')).toBeTruthy()
    expect(screen.getByText('Pate Cá Ngừ Cho Mèo Trưởng Thành')).toBeTruthy()
    expect(screen.getAllByText('Royal Canin').length).toBeGreaterThan(0)
    expect(screen.getByText(/280\.000/)).toBeTruthy()
    expect(screen.getByText(/Hết hàng/i)).toBeTruthy()
  })

  it('applies search, species, category, brand, and sort filters to catalogApi.listProducts', async () => {
    const listSpy = vi.spyOn(catalogApi, 'listProducts').mockResolvedValue({
      items: SAMPLE_PRODUCTS,
      meta: { page: 0, size: 12, total: 2 },
    })

    renderCatalogPage()
    await screen.findByText('Hạt Royal Canin Puppy Gà & Gạo')

    fireEvent.change(screen.getByLabelText(/Tìm kiếm sản phẩm/i), {
      target: { value: 'Royal' },
    })
    fireEvent.change(screen.getByLabelText(/Loài thú cưng/i), {
      target: { value: 'DOG' },
    })
    fireEvent.change(screen.getByLabelText(/Thương hiệu/i), {
      target: { value: '10' },
    })
    fireEvent.change(screen.getByLabelText(/Sắp xếp/i), {
      target: { value: 'price_asc' },
    })

    await waitFor(() => {
      const lastCall = listSpy.mock.calls[listSpy.mock.calls.length - 1][0]
      expect(lastCall).toMatchObject({
        q: 'Royal',
        species: 'DOG',
        brandId: 10,
        sort: 'price_asc',
      })
    })
  })

  it('fetches customer pets and applies excludeAllergens when selecting pet safety filter', async () => {
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-customer',
      refreshToken: 'rt-customer',
      expiresInSeconds: 900,
      user: {
        id: 2,
        email: 'customer@petcare.local',
        fullName: 'Nguyễn Minh',
        phone: '0901112233',
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    const listSpy = vi.spyOn(catalogApi, 'listProducts').mockResolvedValue({
      items: SAMPLE_PRODUCTS,
      meta: { page: 0, size: 12, total: 2 },
    })
    vi.spyOn(petApi, 'listPets').mockResolvedValueOnce(SAMPLE_PETS)

    renderCatalogPage()

    const petButton = await screen.findByRole('button', { name: /Lọc an toàn cho bé Mochi/i })
    fireEvent.click(petButton)

    await waitFor(() => {
      const lastCall = listSpy.mock.calls[listSpy.mock.calls.length - 1][0]
      expect(lastCall?.excludeAllergens).toEqual(['CHICKEN', 'DAIRY'])
    })
  })

  it('shows empty state and error alert when catalog loading fails', async () => {
    vi.spyOn(catalogApi, 'listProducts')
      .mockResolvedValueOnce({ items: [], meta: { page: 0, size: 12, total: 0 } })
      .mockRejectedValueOnce(new Error('Không thể tải danh sách sản phẩm'))

    renderCatalogPage()

    expect(await screen.findByText(/Không tìm thấy sản phẩm phù hợp/i)).toBeTruthy()

    fireEvent.change(screen.getByLabelText(/Sắp xếp/i), {
      target: { value: 'price_desc' },
    })

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Không thể tải danh sách sản phẩm')
    })
  })

  it('shows pet error notice instead of empty-pet prompt when fetching customer pets fails', async () => {
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-customer',
      refreshToken: 'rt-customer',
      expiresInSeconds: 900,
      user: {
        id: 2,
        email: 'customer@petcare.local',
        fullName: 'Nguyễn Minh',
        phone: '0901112233',
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })

    vi.spyOn(catalogApi, 'listProducts').mockResolvedValue({
      items: SAMPLE_PRODUCTS,
      meta: { page: 0, size: 12, total: 2 },
    })
    vi.spyOn(petApi, 'listPets').mockRejectedValueOnce(new Error('Network error'))

    renderCatalogPage()

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Không thể tải hồ sơ thú cưng')
    })
    expect(screen.queryByText(/Bạn chưa thêm hồ sơ thú cưng nào/i)).toBeNull()
  })
})
