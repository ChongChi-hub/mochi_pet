import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { orderApi } from '../lib/orderApi'
import { paymentApi } from '../lib/paymentApi'
import { useAuthStore } from '../stores/authStore'
import type { OrderDetailResponse, OrderSummaryResponse } from '../types/commerce'
import { AdminOrdersPage } from './AdminOrdersPage'

const SAMPLE_ADMIN_ORDERS: OrderSummaryResponse[] = [
  {
    id: 301,
    code: 'MP20261219ADM01',
    status: 'CONFIRMED',
    paymentMethod: 'COD',
    paymentStatus: 'PENDING',
    total: 310000,
    itemCount: 1,
    receiverName: 'Nguyễn Văn An',
    receiverPhone: '0901234567',
    createdAt: '2026-12-19T10:00:00Z',
  },
  {
    id: 302,
    code: 'MP20261219REF02',
    status: 'CANCELLED',
    paymentMethod: 'PAYOS',
    paymentStatus: 'PAID',
    total: 560000,
    itemCount: 2,
    receiverName: 'Trần Bình',
    receiverPhone: '0912345678',
    createdAt: '2026-12-19T11:00:00Z',
  },
]

const DETAIL_CONFIRMED: OrderDetailResponse = {
  id: 301,
  code: 'MP20261219ADM01',
  status: 'CONFIRMED',
  paymentMethod: 'COD',
  paymentStatus: 'PENDING',
  subtotal: 280000,
  shippingFee: 30000,
  discount: 0,
  total: 310000,
  receiverName: 'Nguyễn Văn An',
  receiverPhone: '0901234567',
  shippingAddress: '12 Nguyễn Huệ, Quận 1, TP.HCM',
  note: null,
  canCancel: true,
  latestPaymentId: null,
  latestPaymentTxnRef: null,
  latestPaymentStatus: null,
  items: [
    {
      id: 1,
      variantId: 1001,
      productName: 'Hạt Royal Canin Puppy',
      variantName: 'Gói 1kg',
      sku: 'RC-PUP-1KG',
      unitPrice: 280000,
      quantity: 1,
      lineTotal: 280000,
    },
  ],
  createdAt: '2026-12-19T10:00:00Z',
  updatedAt: '2026-12-19T10:00:00Z',
}

const DETAIL_REFUND_PENDING: OrderDetailResponse = {
  ...DETAIL_CONFIRMED,
  id: 302,
  code: 'MP20261219REF02',
  status: 'CANCELLED',
  paymentMethod: 'PAYOS',
  paymentStatus: 'PAID',
  subtotal: 600000,
  shippingFee: 0,
  discount: 40000,
  total: 560000,
  canCancel: false,
  latestPaymentId: 777,
  latestPaymentTxnRef: 'MP20261219REF02-1',
  latestPaymentStatus: 'REFUND_PENDING',
}

function setStaffRole(role: 'ADMIN' | 'SALES') {
  useAuthStore.getState().setAuth({
    accessToken: `jwt-${role}`,
    refreshToken: `rt-${role}`,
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

function renderAdminOrdersPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminOrdersPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminOrdersPage', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('filters orders, opens detail panel via getAdminOrder, and advances status for SALES without refund button', async () => {
    setStaffRole('SALES')
    const listSpy = vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: SAMPLE_ADMIN_ORDERS,
      meta: { page: 0, size: 20, total: 2 },
    })
    const getDetailSpy = vi
      .spyOn(orderApi, 'getAdminOrder')
      .mockResolvedValueOnce(DETAIL_CONFIRMED)
      .mockResolvedValueOnce(DETAIL_REFUND_PENDING)
    const updateStatusSpy = vi
      .spyOn(orderApi, 'updateAdminOrderStatus')
      .mockResolvedValueOnce({ ...DETAIL_CONFIRMED, status: 'PROCESSING' })

    renderAdminOrdersPage()
    expect(await screen.findByText('MP20261219ADM01')).toBeTruthy()

    // Search and filter
    fireEvent.change(screen.getByLabelText(/Tìm kiếm đơn hàng/i), {
      target: { value: '0901234567' },
    })
    fireEvent.change(screen.getByLabelText(/Lọc phương thức thanh toán/i), {
      target: { value: 'COD' },
    })
    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({
        q: '0901234567',
        status: '',
        paymentMethod: 'COD',
        page: 0,
        size: 20,
      })
    })

    // Open detail of CONFIRMED order & transition to PROCESSING
    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })
    fireEvent.click(detailBtns[0])

    await waitFor(() => {
      expect(getDetailSpy).toHaveBeenCalledWith('MP20261219ADM01')
    })
    expect(await screen.findByText(/12 Nguyễn Huệ, Quận 1, TP.HCM/)).toBeTruthy()
    expect(screen.getByText('Phí vận chuyển')).toBeTruthy()
    expect(screen.queryByText(/\bShip\b/)).toBeNull()
    expect(screen.queryByText('Giảm giá')).toBeNull()

    fireEvent.click(screen.getByRole('button', { name: /Chuẩn bị hàng/i }))
    await waitFor(() => {
      expect(updateStatusSpy).toHaveBeenCalledWith('MP20261219ADM01', 'PROCESSING')
    })

    // Open detail of REFUND_PENDING order as SALES -> confirmManualRefund MUST NOT appear & discount shows
    fireEvent.click(detailBtns[1])
    await screen.findByText('MP20261219REF02-1')
    expect(screen.getByText('Giảm giá')).toBeTruthy()
    expect(screen.queryByRole('button', { name: /Xác nhận đã hoàn tiền/i })).toBeNull()
  })

  it('shows confirmManualRefund ONLY for ADMIN when latestPaymentStatus is REFUND_PENDING', async () => {
    setStaffRole('ADMIN')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: [SAMPLE_ADMIN_ORDERS[1]],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getAdminOrder')
      .mockResolvedValueOnce(DETAIL_REFUND_PENDING)
      .mockResolvedValueOnce({
        ...DETAIL_REFUND_PENDING,
        paymentStatus: 'REFUNDED',
        latestPaymentStatus: 'REFUNDED',
      })
    const refundSpy = vi.spyOn(paymentApi, 'confirmManualRefund').mockResolvedValueOnce({
      id: 777,
      orderId: 302,
      orderCode: 'MP20261219REF02',
      paymentType: 'ORDER_FULL',
      provider: 'PAYOS',
      txnRef: 'MP20261219REF02-1',
      amount: 560000,
      status: 'REFUNDED',
      paidAt: null,
      createdAt: '2026-12-19T11:00:00Z',
    })

    renderAdminOrdersPage()
    expect(await screen.findByText('MP20261219REF02')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Chi tiết/i }))
    const refundBtn = await screen.findByRole('button', { name: /Xác nhận đã hoàn tiền/i })
    fireEvent.click(refundBtn)

    await waitFor(() => {
      expect(refundSpy).toHaveBeenCalledWith(777)
    })
    expect(await screen.findByRole('status')).toBeTruthy()
  })
})
