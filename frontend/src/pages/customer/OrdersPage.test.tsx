import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { browserNavigation } from '../../lib/api'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import type { OrderDetailResponse, OrderSummaryResponse } from '../../types/commerce'
import { OrderDetailPage } from './OrderDetailPage'
import { OrdersPage } from './OrdersPage'

const SAMPLE_ORDERS: OrderSummaryResponse[] = [
  {
    id: 201,
    code: 'MP20261219COD01',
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
    id: 202,
    code: 'MP20261219PAY02',
    status: 'PENDING_PAYMENT',
    paymentMethod: 'PAYOS',
    paymentStatus: 'PENDING',
    total: 560000,
    itemCount: 2,
    receiverName: 'Nguyễn Văn An',
    receiverPhone: '0901234567',
    shipperId: 12,
    shipperName: 'Nguyễn Văn Giao',
    shipperPhone: '0988777666',
    createdAt: '2026-12-19T11:00:00Z',
  },
]

const SAMPLE_PAYOS_ORDER_DETAIL: OrderDetailResponse = {
  id: 202,
  code: 'MP20261219PAY02',
  status: 'PENDING_PAYMENT',
  paymentMethod: 'PAYOS',
  paymentStatus: 'PENDING',
  subtotal: 560000,
  shippingFee: 0,
  discount: 0,
  total: 560000,
  receiverName: 'Nguyễn Văn An',
  receiverPhone: '0901234567',
  shippingAddress: '12 Nguyễn Huệ, Quận 1, TP.HCM',
  note: 'Gọi trước khi giao',
  canCancel: true,
  latestPaymentId: 88,
  latestPaymentTxnRef: '1734760000202',
  latestPaymentStatus: 'PENDING',
  items: [
    {
      id: 1,
      variantId: 1001,
      productName: 'Hạt Royal Canin Puppy',
      variantName: 'Gói 1kg',
      sku: 'RC-PUP-1KG',
      unitPrice: 280000,
      quantity: 2,
      lineTotal: 560000,
    },
  ],
  createdAt: '2026-12-19T11:00:00Z',
  updatedAt: '2026-12-19T11:00:00Z',
}

function renderOrdersRoute(initialEntry = '/orders') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/orders" element={<OrdersPage />} />
          <Route path="/orders/:code" element={<OrderDetailPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('OrdersPage & OrderDetailPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('lists orders, filters by status tabs, and links each order to /orders/:code', async () => {
    const listSpy = vi
      .spyOn(orderApi, 'listOrders')
      .mockResolvedValueOnce({
        items: SAMPLE_ORDERS,
        meta: { page: 0, size: 10, total: 12 },
      })
      .mockResolvedValueOnce({
        items: [SAMPLE_ORDERS[0]],
        meta: { page: 0, size: 10, total: 1 },
      })

    renderOrdersRoute('/orders')

    expect(await screen.findByText('MP20261219COD01')).toBeTruthy()
    expect(screen.getByText('MP20261219PAY02')).toBeTruthy()
    expect(screen.getByText(/Shipper giao hàng:/)).toBeTruthy()
    expect(screen.getByText(/0988777666/)).toBeTruthy()

    const links = screen.getAllByRole('link', { name: /Xem chi tiết/i })
    expect(links[0].getAttribute('href')).toBe('/orders/MP20261219COD01')

    fireEvent.click(screen.getByRole('button', { name: 'Đã xác nhận' }))
    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({ status: 'CONFIRMED', page: 0, size: 10 })
    })
  })

  it('renders OrderDetailPage with retry PayOS and cancel actions when eligible', async () => {
    vi.spyOn(orderApi, 'getOrder').mockResolvedValueOnce(SAMPLE_PAYOS_ORDER_DETAIL)
    const retrySpy = vi.spyOn(paymentApi, 'createPayosPayment').mockResolvedValueOnce({
      checkoutUrl: 'https://pay.payos.vn/web/retry',
      qrCode: '000201010212...',
      paymentLinkId: 'link-retry',
      txnRef: '1734760000999',
      payosOrderCode: 1734760000999,
      amount: 560000,
      orderCode: 'MP20261219PAY02',
      bookingCode: null,
    })
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})
    const cancelSpy = vi.spyOn(orderApi, 'cancelOrder').mockResolvedValueOnce({
      ...SAMPLE_PAYOS_ORDER_DETAIL,
      status: 'CANCELLED',
      canCancel: false,
      latestPaymentStatus: 'FAILED',
    })

    renderOrdersRoute('/orders/MP20261219PAY02')

    expect(await screen.findByText('Hạt Royal Canin Puppy')).toBeTruthy()
    expect(screen.getByText(/12 Nguyễn Huệ, Quận 1, TP.HCM/)).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Thanh toán lại qua PayOS/i }))
    await waitFor(() => {
      expect(retrySpy).toHaveBeenCalledWith('MP20261219PAY02')
      expect(assignSpy).toHaveBeenCalledWith('https://pay.payos.vn/web/retry')
    })

    fireEvent.click(screen.getByRole('button', { name: /Hủy đơn hàng/i }))
    await waitFor(() => {
      expect(cancelSpy).toHaveBeenCalledWith('MP20261219PAY02')
    })
    expect(await screen.findByText('Đã hủy')).toBeTruthy()
  })

  it('hides cancel and PayOS retry buttons when order is not eligible', async () => {
    vi.spyOn(orderApi, 'getOrder').mockResolvedValueOnce({
      ...SAMPLE_PAYOS_ORDER_DETAIL,
      status: 'SHIPPING',
      paymentMethod: 'COD',
      paymentStatus: 'PENDING',
      canCancel: false,
      shipperId: 12,
      shipperName: 'Nguyễn Văn Giao',
      shipperPhone: '0988777666',
      shipperAssignedAt: '2026-12-19T12:00:00Z',
    })

    renderOrdersRoute('/orders/MP20261219PAY02')
    await screen.findByText('Hạt Royal Canin Puppy')

    expect(screen.getByText(/Nguyễn Văn Giao/)).toBeTruthy()
    expect(screen.getByRole('link', { name: '0988777666' }).getAttribute('href')).toBe('tel:0988777666')
    expect(screen.queryByRole('button', { name: /Hủy đơn hàng/i })).toBeNull()
    expect(screen.queryByRole('button', { name: /Thanh toán lại qua PayOS/i })).toBeNull()
  })

  it('refreshes order detail when PayOS retry fails with conflict', async () => {
    const getOrderSpy = vi
      .spyOn(orderApi, 'getOrder')
      .mockResolvedValueOnce(SAMPLE_PAYOS_ORDER_DETAIL)
      .mockResolvedValueOnce({
        ...SAMPLE_PAYOS_ORDER_DETAIL,
        status: 'CONFIRMED',
        paymentStatus: 'PAID',
        latestPaymentStatus: 'SUCCESS',
      })
    vi.spyOn(paymentApi, 'createPayosPayment').mockRejectedValueOnce(
      new Error('Order is not eligible for PayOS payment'),
    )

    renderOrdersRoute('/orders/MP20261219PAY02')
    const retryBtn = await screen.findByRole('button', { name: /Thanh toán lại qua PayOS/i })
    fireEvent.click(retryBtn)

    await waitFor(() => {
      expect(getOrderSpy).toHaveBeenCalledTimes(2)
    })
    expect(await screen.findByRole('alert')).toBeTruthy()
    expect(await screen.findByText('Đã xác nhận')).toBeTruthy()
  })

  it('renders DELIVERY_FAILED tab and failure reason on OrdersPage and OrderDetailPage', async () => {
    const failedSummary: OrderSummaryResponse = {
      ...SAMPLE_ORDERS[0],
      status: 'DELIVERY_FAILED',
      deliveryFailureReason: 'Thuê bao không liên lạc được',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 1,
    }
    const listSpy = vi.spyOn(orderApi, 'listOrders').mockResolvedValue({
      items: [failedSummary],
      meta: { page: 0, size: 10, total: 1 },
    })
    vi.spyOn(orderApi, 'getOrder').mockResolvedValueOnce({
      ...SAMPLE_PAYOS_ORDER_DETAIL,
      code: 'MP20261219COD01',
      status: 'DELIVERY_FAILED',
      paymentMethod: 'COD',
      paymentStatus: 'PENDING',
      canCancel: false,
      deliveryFailureReason: 'Thuê bao không liên lạc được',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 1,
    })

    const { unmount } = renderOrdersRoute('/orders')
    expect(
      await screen.findByText(/Lý do giao chưa thành công: Thuê bao không liên lạc được/),
    ).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Giao không thành công' }))
    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({
        status: 'DELIVERY_FAILED',
        page: 0,
        size: 10,
      })
    })

    unmount()
    renderOrdersRoute('/orders/MP20261219COD01')
    expect(await screen.findByText(/Thuê bao không liên lạc được/)).toBeTruthy()
    expect(screen.getByText(/Số lần giao thất bại: 1/i)).toBeTruthy()
    expect(
      screen.getByText(
        /Shop\/Shipper sẽ liên hệ giao lại hoặc hỗ trợ hủy đơn \(và hoàn tiền nếu đã thanh toán PayOS\)\./i,
      ),
    ).toBeTruthy()
  })
})
