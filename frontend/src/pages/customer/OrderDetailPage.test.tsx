import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { useEffect } from 'react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import type { OrderDetailResponse, OrderLocationPayload } from '../../types/commerce'
import { OrderDetailPage } from './OrderDetailPage'

const wsHandlers = vi.hoisted(() => new Map<string, (data: unknown) => void>())

vi.mock('../../contexts/WebSocketContext', () => ({
  useWebSocketSubscription: (
    destination: string | null | undefined,
    onMessage: (data: unknown) => void,
    enabled = true,
  ) => {
    useEffect(() => {
      if (!enabled || !destination) {
        return
      }
      wsHandlers.set(destination, onMessage)
      return () => {
        wsHandlers.delete(destination)
      }
    }, [destination, enabled, onMessage])
  },
}))

const BASE_PAID_ORDER: OrderDetailResponse = {
  id: 310,
  code: 'MP20261223PAID1',
  status: 'CONFIRMED',
  paymentMethod: 'PAYOS',
  paymentStatus: 'PAID',
  subtotal: 560000,
  shippingFee: 0,
  discount: 0,
  total: 560000,
  receiverName: 'Nguyễn Văn An',
  receiverPhone: '0901234567',
  shippingAddress: '12 Nguyễn Huệ, Quận 1, TP.HCM',
  note: null,
  canCancel: true,
  latestPaymentId: 801,
  latestPaymentTxnRef: 'MP20261223PAID1-1',
  latestPaymentStatus: 'SUCCESS',
  latestRefundBankInfo: null,
  latestPaymentRefundedAt: null,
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
  createdAt: '2026-12-23T01:00:00Z',
  updatedAt: '2026-12-23T01:05:00Z',
}

function renderOrderDetail(code = 'MP20261223PAID1') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[`/orders/${code}`]}>
        <Routes>
          <Route path="/orders/:code" element={<OrderDetailPage />} />
          <Route path="/orders" element={<div>Danh sách đơn hàng</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('OrderDetailPage refund bank flow', () => {
  afterEach(() => {
    wsHandlers.clear()
    cleanup()
    vi.restoreAllMocks()
  })

  it('opens refund bank form on PAID order cancellation, validates input, and submits bank info', async () => {
    vi.spyOn(orderApi, 'getOrder').mockResolvedValueOnce(BASE_PAID_ORDER)
    const cancelSpy = vi.spyOn(orderApi, 'cancelOrder').mockResolvedValueOnce({
      ...BASE_PAID_ORDER,
      status: 'CANCELLED',
      canCancel: false,
      latestPaymentStatus: 'REFUND_PENDING',
      latestRefundBankInfo: {
        bankCode: '970436',
        bankName: 'Vietcombank',
        accountNumber: '0123456789',
        accountName: 'NGUYEN VAN AN',
        submittedAt: '2026-12-23T05:00:00Z',
      },
    })

    renderOrderDetail()

    const cancelBtn = await screen.findByRole('button', { name: /Hủy đơn hàng/i })
    fireEvent.click(cancelBtn)

    // Form opens instead of cancelling immediately
    expect(cancelSpy).not.toHaveBeenCalled()
    expect(await screen.findByLabelText(/Ngân hàng nhận hoàn tiền/i)).toBeTruthy()

    // Validation catches short account number
    fireEvent.change(screen.getByLabelText(/Ngân hàng nhận hoàn tiền/i), {
      target: { value: '970436' },
    })
    fireEvent.change(screen.getByLabelText(/Số tài khoản/i), {
      target: { value: '12' },
    })
    fireEvent.change(screen.getByLabelText(/Tên chủ tài khoản/i), {
      target: { value: 'NGUYEN VAN AN' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận hủy & gửi STK/i }))

    expect(await screen.findByRole('alert')).toBeTruthy()
    expect(cancelSpy).not.toHaveBeenCalled()

    // Fix account number and submit
    fireEvent.change(screen.getByLabelText(/Số tài khoản/i), {
      target: { value: '0123456789' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận hủy & gửi STK/i }))

    await waitFor(() => {
      expect(cancelSpy).toHaveBeenCalledWith('MP20261223PAID1', {
        bankCode: '970436',
        bankName: 'Vietcombank',
        accountNumber: '0123456789',
        accountName: 'NGUYEN VAN AN',
      })
    })
    expect(await screen.findByText('0123456789')).toBeTruthy()
    expect(screen.getByText(/NGUYEN VAN AN/)).toBeTruthy()
  })

  it('allows updating REFUND_PENDING bank info via paymentApi.submitRefundBankInfo', async () => {
    const refundPendingWithBank: OrderDetailResponse = {
      ...BASE_PAID_ORDER,
      status: 'CANCELLED',
      canCancel: false,
      latestPaymentStatus: 'REFUND_PENDING',
      latestRefundBankInfo: {
        bankCode: '970436',
        bankName: 'Vietcombank',
        accountNumber: '0123456789',
        accountName: 'NGUYEN VAN AN',
        submittedAt: '2026-12-23T05:00:00Z',
      },
    }
    const updatedOrder: OrderDetailResponse = {
      ...refundPendingWithBank,
      latestRefundBankInfo: {
        bankCode: '970422',
        bankName: 'MB Bank',
        accountNumber: '8888999900',
        accountName: 'NGUYEN VAN AN',
        submittedAt: '2026-12-23T05:10:00Z',
      },
    }

    const getOrderSpy = vi
      .spyOn(orderApi, 'getOrder')
      .mockResolvedValueOnce(refundPendingWithBank)
      .mockResolvedValueOnce(updatedOrder)

    const submitSpy = vi.spyOn(paymentApi, 'submitRefundBankInfo').mockResolvedValueOnce({
      id: 801,
      orderId: 310,
      orderCode: 'MP20261223PAID1',
      paymentType: 'ORDER_FULL',
      provider: 'PAYOS',
      txnRef: 'MP20261223PAID1-1',
      amount: 560000,
      status: 'REFUND_PENDING',
      paidAt: '2026-12-23T01:05:00Z',
      createdAt: '2026-12-23T01:00:00Z',
      refundBankInfo: updatedOrder.latestRefundBankInfo,
    })

    renderOrderDetail()

    expect(await screen.findByText('0123456789')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /Cập nhật tài khoản hoàn tiền/i }))

    fireEvent.change(screen.getByLabelText(/Ngân hàng nhận hoàn tiền/i), {
      target: { value: '970422' },
    })
    fireEvent.change(screen.getByLabelText(/Số tài khoản/i), {
      target: { value: '8888999900' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Lưu tài khoản hoàn tiền/i }))

    await waitFor(() => {
      expect(submitSpy).toHaveBeenCalledWith(801, {
        bankCode: '970422',
        bankName: 'MB Bank',
        accountNumber: '8888999900',
        accountName: 'NGUYEN VAN AN',
      })
      expect(getOrderSpy).toHaveBeenCalledTimes(2)
    })
    expect(await screen.findByText('8888999900')).toBeTruthy()
  })

  it('shows refunded bank info and timestamp when latestPaymentStatus is REFUNDED', async () => {
    vi.spyOn(orderApi, 'getOrder').mockResolvedValueOnce({
      ...BASE_PAID_ORDER,
      status: 'CANCELLED',
      paymentStatus: 'REFUNDED',
      canCancel: false,
      latestPaymentStatus: 'REFUNDED',
      latestPaymentRefundedAt: '2026-12-23T06:30:00Z',
      latestRefundBankInfo: {
        bankCode: '970407',
        bankName: 'Techcombank',
        accountNumber: '190333444555',
        accountName: 'TRAN THI BINH',
        submittedAt: '2026-12-23T05:00:00Z',
      },
    })

    renderOrderDetail()

    expect(await screen.findByText(/Đã hoàn tiền về tài khoản/i)).toBeTruthy()
    expect(screen.getByText('190333444555')).toBeTruthy()
    expect(screen.getByText(/TRAN THI BINH/)).toBeTruthy()
  })

  it('renders live map tracking for SHIPPING order and updates shipper marker on WebSocket push', async () => {
    vi.spyOn(orderApi, 'getOrder').mockResolvedValueOnce({
      ...BASE_PAID_ORDER,
      code: 'MP20261223SHIP1',
      status: 'SHIPPING',
      branchName: 'Mochi Pet HQ',
      shippingDistanceKm: 4.2,
      shippingLat: 10.785,
      shippingLng: 106.71,
      voucherCode: 'MOCHI10',
      discount: 20000,
    })

    renderOrderDetail('MP20261223SHIP1')

    expect(await screen.findByTestId('customer-order-tracking-map')).toBeTruthy()
    expect(screen.getAllByText(/Mochi Pet HQ/).length).toBeGreaterThan(0)
    expect(screen.getByText(/Giảm giá \(MOCHI10\)/)).toBeTruthy()

    const payload: OrderLocationPayload = {
      orderCode: 'MP20261223SHIP1',
      latitude: 10.78123,
      longitude: 106.70456,
      currentRoad: 'Đường Lê Lợi, Phường Bến Nghé, Quận 1',
      updatedAt: '2026-12-23T09:15:00Z',
    }
    act(() => {
      wsHandlers.get('/user/queue/orders/MP20261223SHIP1/location')?.(payload)
    })

    expect(await screen.findByText(/Vị trí Shipper: 10\.78123, 106\.70456/)).toBeTruthy()
    const roadBanner = await screen.findByTestId('shipper-current-road-banner')
    expect(roadBanner.textContent).toContain('Đường Lê Lợi, Phường Bến Nghé, Quận 1')
  })
})
