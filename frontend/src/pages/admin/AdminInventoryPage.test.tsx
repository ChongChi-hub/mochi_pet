import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { adminCatalogApi } from '../../lib/adminCatalogApi'
import { reportApi } from '../../lib/reportApi'
import type { InventoryItemResponse } from '../../types/catalog'
import type { LowStockReportItem } from '../../types/report'
import { AdminInventoryPage } from './AdminInventoryPage'

const SAMPLE_ITEM: InventoryItemResponse = {
  variantId: 1001,
  productId: 101,
  productName: 'Hạt Royal Canin Puppy',
  productStatus: 'ACTIVE',
  sku: 'RC-PUP-1KG',
  variantName: 'Gói 1kg',
  price: 280000,
  stockQty: 10,
}

function renderAdminInventoryPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminInventoryPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminInventoryPage', () => {
  beforeEach(() => {
    vi.spyOn(adminCatalogApi, 'listInventory').mockResolvedValue({
      items: [SAMPLE_ITEM],
      meta: { page: 0, size: 20, total: 1 },
    })
  })

  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('clears prior success banner when client validation fails on import or adjust', async () => {
    vi.spyOn(adminCatalogApi, 'importStock').mockResolvedValueOnce({
      ...SAMPLE_ITEM,
      stockQty: 20,
    })

    renderAdminInventoryPage()
    await screen.findByText('RC-PUP-1KG')

    // First perform a successful import so actionMsg banner is visible
    fireEvent.click(screen.getByRole('button', { name: /Nhập kho/i }))
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận nhập kho/i }))

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('Đã nhập kho SKU RC-PUP-1KG')
    })

    // Trigger client validation error on import form (qty <= 0)
    fireEvent.click(screen.getByRole('button', { name: /Nhập kho/i }))
    fireEvent.change(screen.getByLabelText(/Số lượng nhập/i), { target: { value: '0' } })
    fireEvent.submit(screen.getByLabelText(/Số lượng nhập/i).closest('form')!)

    expect(screen.getByRole('alert').textContent).toContain(
      'Số lượng nhập kho phải là số nguyên lớn hơn 0.',
    )
    expect(screen.queryByRole('status')).toBeNull()

    // Perform another successful import to restore success banner, then test adjust validation
    vi.spyOn(adminCatalogApi, 'importStock').mockResolvedValueOnce({
      ...SAMPLE_ITEM,
      stockQty: 25,
    })
    fireEvent.change(screen.getByLabelText(/Số lượng nhập/i), { target: { value: '5' } })
    fireEvent.submit(screen.getByLabelText(/Số lượng nhập/i).closest('form')!)

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('Đã nhập kho SKU RC-PUP-1KG')
    })

    fireEvent.click(screen.getByRole('button', { name: /Điều chỉnh/i }))
    fireEvent.change(screen.getByLabelText(/Biến động/i), { target: { value: '0' } })
    fireEvent.change(screen.getByLabelText(/Lý do điều chỉnh/i), {
      target: { value: 'Kiểm kê' },
    })
    fireEvent.submit(screen.getByLabelText(/Biến động/i).closest('form')!)

    expect(screen.getByRole('alert').textContent).toContain(
      'Biến động điều chỉnh (delta) phải là số nguyên khác 0.',
    )
    expect(screen.queryByRole('status')).toBeNull()
  })

  it('calls reportApi.getLowStock when toggling "Chỉ hiện sắp hết (<= 5)" without search text and falls back to listInventory when searching', async () => {
    const lowStockItem: LowStockReportItem = {
      variantId: 2002,
      productId: 202,
      productName: 'Pate Whiskas Cá Ngừ',
      productSlug: 'pate-whiskas-ca-ngu',
      variantName: 'Gói 80g',
      sku: 'WHK-TUNA-80G',
      stockQty: 2,
      price: 18000,
      productStatus: 'ACTIVE',
    }
    const lowStockSpy = vi.spyOn(reportApi, 'getLowStock').mockResolvedValue({
      items: [lowStockItem],
      meta: { page: 0, size: 20, total: 1 },
    })

    renderAdminInventoryPage()
    await screen.findByText('RC-PUP-1KG')

    const checkbox = screen.getByRole('checkbox', { name: /Chỉ hiện sắp hết/i })
    fireEvent.click(checkbox)

    await waitFor(() => {
      expect(lowStockSpy).toHaveBeenCalledWith({ threshold: 5, page: 0, size: 20 })
    })
    expect(await screen.findByText('WHK-TUNA-80G')).toBeTruthy()

    // Searching while lowStockOnly is checked falls back to adminCatalogApi.listInventory
    const searchInput = screen.getByLabelText(/Tìm SKU hoặc tên sản phẩm/i)
    fireEvent.change(searchInput, { target: { value: 'RC' } })

    await waitFor(() => {
      expect(adminCatalogApi.listInventory).toHaveBeenCalledWith(
        expect.objectContaining({ lowStockThreshold: 5, q: 'RC', page: 0, size: 20 }),
      )
    })
  })
})
