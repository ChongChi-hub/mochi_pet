import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { adminCatalogApi } from '../../lib/adminCatalogApi'
import { branchApi } from '../../lib/branchApi'
import { catalogApi } from '../../lib/catalogApi'
import * as invoicePdf from '../../lib/invoicePdf'
import { orderApi } from '../../lib/orderApi'
import { voucherApi } from '../../lib/voucherApi'
import { useAuthStore } from '../../stores/authStore'
import type { AdminProductResponse, CategoryResponse } from '../../types/catalog'
import type { OrderDetailResponse } from '../../types/commerce'
import { AdminPosPage } from './AdminPosPage'

const SAMPLE_CATEGORIES: CategoryResponse[] = [
  { id: 1, name: 'Thức ăn hạt', slug: 'thuc-an-hat', parentId: null, children: [] },
]

const SAMPLE_PRODUCTS: AdminProductResponse[] = [
  {
    id: 101,
    name: 'Hạt Royal Canin Poodle',
    slug: 'hat-royal-canin-poodle',
    description: null,
    categoryId: 1,
    categoryName: 'Thức ăn hạt',
    categorySlug: 'thuc-an-hat',
    brandId: 1,
    brandName: 'Royal Canin',
    brandLogoUrl: null,
    targetSpecies: 'DOG',
    targetAgeGroup: 'ADULT',
    isConsumable: true,
    allergenTags: [],
    ingredients: null,
    minPrice: 180000,
    maxPrice: 180000,
    status: 'ACTIVE',
    totalStock: 12,
    thumbnailUrl: null,
    images: [],
    variants: [
      {
        id: 501,
        name: 'Túi 1.5kg',
        sku: 'RC-POODLE-15',
        price: 180000,
        stockQty: 12,
      },
    ],
    createdAt: '2026-12-20T00:00:00Z',
  },
]

const BASE_POS_ORDER: OrderDetailResponse = {
  id: 901,
  code: 'ORD-20261224-POS1',
  status: 'COMPLETED',
  paymentMethod: 'CASH',
  paymentStatus: 'PAID',
  subtotal: 360000,
  shippingFee: 0,
  discount: 0,
  total: 360000,
  receiverName: 'Khách lẻ tại quầy',
  receiverPhone: 'Tại quầy',
  shippingAddress: 'Mua trực tiếp tại quầy Mochi Pet',
  note: null,
  canCancel: false,
  latestPaymentId: 77,
  latestPaymentTxnRef: 'POS-ORD-20261224-POS1-ABCD',
  latestPaymentStatus: 'SUCCESS',
  orderChannel: 'POS',
  items: [
    {
      id: 1,
      variantId: 501,
      productName: 'Hạt Royal Canin Poodle',
      variantName: 'Túi 1.5kg',
      sku: 'RC-POODLE-15',
      unitPrice: 180000,
      quantity: 2,
      lineTotal: 360000,
    },
  ],
  createdAt: '2026-12-24T06:00:00Z',
  updatedAt: '2026-12-24T06:00:00Z',
}

function renderPosPage() {
  useAuthStore.getState().setAuth({
    accessToken: 'jwt-sales',
    refreshToken: 'rt-sales',
    expiresInSeconds: 900,
    user: {
      id: 7,
      email: 'sales@mochipet.local',
      fullName: 'Nhân viên Quầy',
      phone: null,
      avatarUrl: null,
      role: 'SALES',
      status: 'ACTIVE',
    },
  })

  vi.spyOn(catalogApi, 'listCategories').mockResolvedValue(SAMPLE_CATEGORIES)
  vi.spyOn(adminCatalogApi, 'listProducts').mockResolvedValue({
    items: SAMPLE_PRODUCTS,
    meta: { page: 0, size: 100, total: 1 },
  })
  vi.spyOn(branchApi, 'listPublicBranches').mockResolvedValue([
    {
      id: 1,
      name: 'Mochi Pet Quận 1',
      isHeadquarters: true,
      address: '123 Lê Lợi, Q1, TP.HCM',
      phone: '0901234567',
      latitude: 10.77,
      longitude: 106.7,
      isActive: true,
      createdAt: '2026-12-01T00:00:00Z',
      updatedAt: '2026-12-01T00:00:00Z',
    },
  ])
  vi.spyOn(voucherApi, 'listAvailableVouchers').mockResolvedValue([])

  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })

  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminPosPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminPosPage', () => {
  afterEach(() => {
    cleanup()
    if (typeof window.localStorage?.removeItem === 'function') {
      window.localStorage.removeItem('mochipet_pos_drafts_v1')
    }
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('creates CASH POS order, calculates change, and shows completed receipt', async () => {
    const posSpy = vi.spyOn(orderApi, 'createPosOrder').mockResolvedValueOnce({
      order: BASE_POS_ORDER,
      paymentUrl: null,
      qrCode: null,
      txnRef: 'POS-ORD-20261224-POS1-ABCD',
      payosLinkAvailable: false,
    })

    renderPosPage()

    const variantBtn = await screen.findByRole('button', { name: /Túi 1\.5kg/i })
    fireEvent.click(variantBtn)
    fireEvent.click(variantBtn)

    fireEvent.change(screen.getByLabelText(/Tiền khách đưa/i), {
      target: { value: '500000' },
    })
    expect(screen.getByText(/Tiền thối lại/i)).toBeTruthy()
    expect(screen.getByText(/140\.000/)).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Thu tiền mặt & Hoàn tất đơn/i }))

    await waitFor(() => {
      expect(posSpy).toHaveBeenCalledWith({
        items: [{ variantId: 501, quantity: 2 }],
        paymentMethod: 'CASH',
        customerName: undefined,
        customerPhone: undefined,
        customerId: null,
        branchId: 1,
        voucherCode: undefined,
        note: undefined,
      })
    })

    const receiptSection = await screen.findByRole('region', {
      name: 'Hóa đơn vừa thanh toán',
    })
    expect(receiptSection.textContent).toContain('ORD-20261224-POS1')
    expect(receiptSection.textContent).toContain('Tiền mặt tại quầy')
  })

  it('creates PAYOS bank-transfer POS order and allows Sale to confirm transfer at counter', async () => {
    const pendingOrder: OrderDetailResponse = {
      ...BASE_POS_ORDER,
      code: 'ORD-20261224-POS2',
      status: 'PENDING_PAYMENT',
      paymentMethod: 'PAYOS',
      paymentStatus: 'PENDING',
      latestPaymentStatus: 'PENDING',
    }
    const posSpy = vi.spyOn(orderApi, 'createPosOrder').mockResolvedValueOnce({
      order: pendingOrder,
      paymentUrl: 'https://pay.payos.vn/web/pos-ck',
      qrCode: '00020101...',
      txnRef: '17350000123',
      payosLinkAvailable: true,
    })
    const confirmSpy = vi.spyOn(orderApi, 'confirmPosBankTransfer').mockResolvedValueOnce({
      ...pendingOrder,
      status: 'COMPLETED',
      paymentStatus: 'PAID',
      latestPaymentStatus: 'SUCCESS',
    })

    renderPosPage()

    fireEvent.click(await screen.findByRole('button', { name: /Túi 1\.5kg/i }))
    fireEvent.click(screen.getByRole('button', { name: /Chuyển khoản/i }))
    fireEvent.click(screen.getByRole('button', { name: /Tạo đơn chuyển khoản/i }))

    await waitFor(() => {
      expect(posSpy).toHaveBeenCalledWith(
        expect.objectContaining({ paymentMethod: 'PAYOS' }),
      )
    })

    expect(await screen.findByText(/Chờ chuyển khoản đơn/i)).toBeTruthy()
    expect(screen.getByRole('link', { name: /Mở cổng QR PayOS/i }).getAttribute('href')).toBe(
      'https://pay.payos.vn/web/pos-ck',
    )

    fireEvent.click(screen.getByRole('button', { name: /Xác nhận đã nhận chuyển khoản/i }))

    await waitFor(() => {
      expect(confirmSpy).toHaveBeenCalledWith('ORD-20261224-POS2')
    })
    const receiptSection = await screen.findByRole('region', {
      name: 'Hóa đơn vừa thanh toán',
    })
    expect(receiptSection.textContent).toContain('ORD-20261224-POS2')
  })

  it('suggests member customers while typing phone, applies tier discount stackably with voucher, and sends customerId', async () => {
    const searchSpy = vi.spyOn(orderApi, 'searchPosCustomers').mockResolvedValue([
      {
        id: 55,
        fullName: 'Nguyễn Thị Vàng',
        phone: '0901999888',
        email: 'vang@mochipet.local',
        membershipTier: 'GOLD',
        membershipTierLabel: 'Vàng',
        discountPercent: 4,
        totalSpent: 6_200_000,
      },
    ])
    const posSpy = vi.spyOn(orderApi, 'createPosOrder').mockResolvedValueOnce({
      order: {
        ...BASE_POS_ORDER,
        code: 'ORD-20261224-POS3',
        subtotal: 180000,
        memberDiscount: 7200,
        memberTier: 'GOLD',
        total: 172800,
      },
      paymentUrl: null,
      qrCode: null,
      txnRef: 'POS-ORD-20261224-POS3-MEM',
      payosLinkAvailable: false,
    })

    renderPosPage()

    fireEvent.click(await screen.findByRole('button', { name: /Túi 1\.5kg/i }))

    const phoneInput = screen.getByLabelText(/SĐT khách \/ Tìm thành viên/i)
    fireEvent.focus(phoneInput)
    fireEvent.change(phoneInput, { target: { value: '0901' } })

    const suggestion = await screen.findByRole('button', {
      name: /0901999888 · Nguyễn Thị Vàng/i,
    })
    expect(searchSpy).toHaveBeenCalledWith('0901')
    fireEvent.click(suggestion)

    expect(await screen.findByText(/Ưu đãi thành viên Vàng \(-4%\)/i)).toBeTruthy()
    expect(screen.getByText(/-7\.200/)).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Thu tiền mặt & Hoàn tất đơn/i }))

    await waitFor(() => {
      expect(posSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          customerId: 55,
          customerName: 'Nguyễn Thị Vàng',
          customerPhone: '0901999888',
          paymentMethod: 'CASH',
        }),
      )
    })

    const printSpy = vi.spyOn(invoicePdf, 'printOrderInvoice').mockImplementation(() => {})
    const pdfSpy = vi.spyOn(invoicePdf, 'downloadOrderInvoicePdf').mockImplementation(() => true)

    fireEvent.click(await screen.findByRole('button', { name: /In hóa đơn/i }))
    expect(printSpy).toHaveBeenCalledWith(
      expect.objectContaining({ code: 'ORD-20261224-POS3' }),
      undefined,
    )

    fireEvent.click(screen.getByRole('button', { name: /Tải PDF/i }))
    expect(pdfSpy).toHaveBeenCalledWith(
      expect.objectContaining({ code: 'ORD-20261224-POS3' }),
      undefined,
    )
  })

  it('supports multiple hold-bill tabs, barcode Enter-to-add, F2 search focus, and collapsible extra options', async () => {
    renderPosPage()

    const searchInput = await screen.findByLabelText(/Tìm sản phẩm bán tại quầy/i)
    fireEvent.keyDown(window, { key: 'F2' })
    expect(document.activeElement).toBe(searchInput)

    // Scan exact SKU + Enter adds product to Đơn 1 and clears search
    fireEvent.change(searchInput, { target: { value: 'RC-POODLE-15' } })
    fireEvent.keyDown(searchInput, { key: 'Enter' })

    expect((searchInput as HTMLInputElement).value).toBe('')
    expect(screen.getByRole('tab', { name: /Đơn 1 \(1\)/i })).toBeTruthy()

    // Add Đơn 2 tab and verify separate cart
    fireEvent.click(screen.getByRole('button', { name: /Thêm đơn/i }))
    expect(screen.getByRole('tab', { name: /Đơn 2/i }).getAttribute('aria-selected')).toBe('true')
    expect(screen.getByText(/Chọn sản phẩm bên trái hoặc quét mã SKU/i)).toBeTruthy()

    // Switch back to Đơn 1 and verify item is still there
    fireEvent.click(screen.getByRole('tab', { name: /Đơn 1 \(1\)/i }))
    expect(screen.getByRole('button', { name: /Tăng số lượng Túi 1\.5kg/i })).toBeTruthy()

    // Collapsible extra options toggle reveals voucher & note inputs
    expect(screen.queryByLabelText(/Ghi chú đơn hàng/i)).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: /Mã giảm giá, chi nhánh & ghi chú/i }))
    expect(screen.getByLabelText(/Ghi chú đơn hàng/i)).toBeTruthy()
  })
})
