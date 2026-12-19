import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { adminCatalogApi } from '../lib/adminCatalogApi'
import { catalogApi } from '../lib/catalogApi'
import { uploadApi } from '../lib/uploadApi'
import { useAuthStore } from '../stores/authStore'
import type { AdminProductResponse, BrandResponse, CategoryResponse } from '../types/catalog'
import { AdminCatalogPage } from './AdminCatalogPage'

const SAMPLE_CATEGORIES: CategoryResponse[] = [
  { id: 1, name: 'Thức ăn cho chó', slug: 'thuc-an-cho-cho', parentId: null, children: [] },
]

const SAMPLE_BRANDS: BrandResponse[] = [
  { id: 10, name: 'Royal Canin', logoUrl: null },
]

const SAMPLE_ADMIN_PRODUCTS: AdminProductResponse[] = [
  {
    id: 101,
    name: 'Hạt Royal Canin Puppy Gà & Gạo',
    slug: 'hat-royal-canin-puppy-ga-gao',
    description: 'Dinh dưỡng cho chó con',
    categoryId: 1,
    categoryName: 'Thức ăn cho chó',
    categorySlug: 'thuc-an-cho-cho',
    brandId: 10,
    brandName: 'Royal Canin',
    brandLogoUrl: null,
    targetSpecies: 'DOG',
    targetAgeGroup: 'PUPPY_KITTEN',
    isConsumable: true,
    allergenTags: ['CHICKEN'],
    ingredients: 'Thịt gà, gạo lứt',
    status: 'ACTIVE',
    minPrice: 280000,
    maxPrice: 280000,
    totalStock: 10,
    thumbnailUrl: null,
    variants: [{ id: 1001, sku: 'RC-PUP-1KG', name: 'Gói 1kg', price: 280000, stockQty: 10 }],
    images: [],
    createdAt: '2026-12-18T00:00:00Z',
  },
]

function setUserRole(role: 'ADMIN' | 'SALES') {
  useAuthStore.getState().setAuth({
    accessToken: `jwt-${role.toLowerCase()}`,
    refreshToken: `rt-${role.toLowerCase()}`,
    expiresInSeconds: 900,
    user: {
      id: role === 'ADMIN' ? 1 : 3,
      email: `${role.toLowerCase()}@petcare.local`,
      fullName: role === 'ADMIN' ? 'Quản trị viên' : 'Nhân viên Sales',
      phone: '0901112233',
      avatarUrl: null,
      role,
      status: 'ACTIVE',
    },
  })
}

function renderAdminCatalogPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminCatalogPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminCatalogPage', () => {
  beforeEach(() => {
    setUserRole('ADMIN')
    vi.spyOn(catalogApi, 'listCategories').mockResolvedValue(SAMPLE_CATEGORIES)
    vi.spyOn(catalogApi, 'listBrands').mockResolvedValue(SAMPLE_BRANDS)
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('loads and displays admin products with status and SKU summary', async () => {
    vi.spyOn(adminCatalogApi, 'listProducts').mockResolvedValueOnce({
      items: SAMPLE_ADMIN_PRODUCTS,
      meta: { page: 0, size: 20, total: 1 },
    })

    renderAdminCatalogPage()

    expect(await screen.findByText('Hạt Royal Canin Puppy Gà & Gạo')).toBeTruthy()
    expect(screen.getByText('ACTIVE')).toBeTruthy()
    expect(screen.getByText(/10 sản phẩm/i)).toBeTruthy()
  })

  it('creates a new product with allergenTags and isConsumable', async () => {
    vi.spyOn(adminCatalogApi, 'listProducts')
      .mockResolvedValueOnce({ items: [], meta: { page: 0, size: 20, total: 0 } })
      .mockResolvedValueOnce({
        items: SAMPLE_ADMIN_PRODUCTS,
        meta: { page: 0, size: 20, total: 1 },
      })

    const createSpy = vi
      .spyOn(adminCatalogApi, 'createProduct')
      .mockResolvedValueOnce(SAMPLE_ADMIN_PRODUCTS[0])

    renderAdminCatalogPage()
    await screen.findByText(/Chưa có sản phẩm nào/i)

    fireEvent.click(screen.getByRole('button', { name: /Thêm sản phẩm/i }))

    fireEvent.change(screen.getByLabelText(/Tên sản phẩm/i), {
      target: { value: 'Hạt Royal Canin Puppy Gà & Gạo' },
    })
    fireEvent.change(screen.getByLabelText(/Slug/i), {
      target: { value: 'hat-royal-canin-puppy-ga-gao' },
    })
    fireEvent.change(screen.getByLabelText(/^Danh mục/i), {
      target: { value: '1' },
    })
    fireEvent.change(screen.getByLabelText(/^Thương hiệu/i), {
      target: { value: '10' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Thịt gà' }))

    fireEvent.click(screen.getByRole('button', { name: /Lưu sản phẩm/i }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledTimes(1)
    })

    expect(createSpy.mock.calls[0][0]).toMatchObject({
      name: 'Hạt Royal Canin Puppy Gà & Gạo',
      slug: 'hat-royal-canin-puppy-ga-gao',
      categoryId: 1,
      brandId: 10,
      isConsumable: true,
      allergenTags: ['CHICKEN'],
    })
  })

  it('toggles visibility status and adds variant & product image via uploadApi', async () => {
    vi.spyOn(adminCatalogApi, 'listProducts').mockResolvedValue({
      items: SAMPLE_ADMIN_PRODUCTS,
      meta: { page: 0, size: 20, total: 1 },
    })

    const statusSpy = vi.spyOn(adminCatalogApi, 'updateProductStatus').mockResolvedValueOnce({
      ...SAMPLE_ADMIN_PRODUCTS[0],
      status: 'HIDDEN',
    })
    const variantSpy = vi.spyOn(adminCatalogApi, 'createVariant').mockResolvedValueOnce({
      id: 1002,
      sku: 'RC-PUP-2KG',
      name: 'Gói 2kg',
      price: 520000,
      stockQty: 5,
    })
    const uploadSpy = vi
      .spyOn(uploadApi, 'uploadImage')
      .mockResolvedValueOnce('https://res.cloudinary.com/demo/image/upload/products/rc.jpg')
    const imageSpy = vi.spyOn(adminCatalogApi, 'addProductImage').mockResolvedValueOnce({
      id: 502,
      url: 'https://res.cloudinary.com/demo/image/upload/products/rc.jpg',
      sortOrder: 0,
    })

    renderAdminCatalogPage()
    await screen.findByText('Hạt Royal Canin Puppy Gà & Gạo')

    fireEvent.click(screen.getByRole('button', { name: /Ẩn sản phẩm/i }))
    await waitFor(() => {
      expect(statusSpy).toHaveBeenCalledWith(101, 'HIDDEN')
    })

    fireEvent.click(screen.getByRole('button', { name: /Biến thể & Ảnh/i }))

    fireEvent.change(screen.getByLabelText(/Mã SKU/i), { target: { value: 'RC-PUP-2KG' } })
    fireEvent.change(screen.getByLabelText(/Tên biến thể/i), { target: { value: 'Gói 2kg' } })
    fireEvent.change(screen.getByLabelText(/Giá bán \(VND\)/i), { target: { value: '520000' } })
    fireEvent.change(screen.getByLabelText(/Tồn kho ban đầu/i), { target: { value: '5' } })
    fireEvent.click(screen.getByRole('button', { name: /Thêm biến thể/i }))

    await waitFor(() => {
      expect(variantSpy).toHaveBeenCalledWith(101, {
        sku: 'RC-PUP-2KG',
        name: 'Gói 2kg',
        price: 520000,
        stockQty: 5,
      })
    })

    const file = new File(['img'], 'rc.jpg', { type: 'image/jpeg' })
    const fileInput = screen.getByLabelText(/Tải ảnh sản phẩm lên Cloudinary/i)
    fireEvent.change(fileInput, { target: { files: [file] } })

    await waitFor(() => {
      expect(uploadSpy).toHaveBeenCalledWith(file, 'products')
      expect(imageSpy).toHaveBeenCalledWith(101, {
        url: 'https://res.cloudinary.com/demo/image/upload/products/rc.jpg',
        sortOrder: 0,
      })
    })
  })

  it('hides delete product action for SALES and shows visible alert when ADMIN delete fails', async () => {
    setUserRole('SALES')
    vi.spyOn(adminCatalogApi, 'listProducts').mockResolvedValue({
      items: SAMPLE_ADMIN_PRODUCTS,
      meta: { page: 0, size: 20, total: 1 },
    })

    const { unmount } = renderAdminCatalogPage()
    await screen.findByText('Hạt Royal Canin Puppy Gà & Gạo')
    expect(screen.queryByRole('button', { name: /Xóa sản phẩm/i })).toBeNull()
    unmount()

    setUserRole('ADMIN')
    const deleteSpy = vi
      .spyOn(adminCatalogApi, 'deleteProduct')
      .mockRejectedValueOnce(new Error('Không thể xóa sản phẩm đang có dữ liệu liên kết'))

    renderAdminCatalogPage()
    await screen.findByText('Hạt Royal Canin Puppy Gà & Gạo')

    fireEvent.click(screen.getByRole('button', { name: /Xóa sản phẩm/i }))
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận xóa/i }))

    await waitFor(() => {
      expect(deleteSpy).toHaveBeenCalledWith(101)
      expect(screen.getByRole('alert').textContent).toContain(
        'Không thể xóa sản phẩm đang có dữ liệu liên kết',
      )
    })
  })
})
