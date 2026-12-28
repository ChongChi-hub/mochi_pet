import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { paymentApi } from '../../lib/paymentApi'
import { PayosReturnPage } from './PayosReturnPage'

function renderPayosReturn(search = '?orderCode=1734760000123&cancel=false') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[`/payment/payos-return${search}`]}>
        <Routes>
          <Route path="/payment/payos-return" element={<PayosReturnPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('PayosReturnPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders localized Vietnamese copy on PAID status instead of raw English message', async () => {
    vi.spyOn(paymentApi, 'verifyPayosReturn').mockResolvedValueOnce({
      verified: true,
      success: true,
      status: 'PAID',
      orderCode: 'ORD-20261219-ABC123',
      bookingCode: null,
      txnRef: '1734760000123',
      amount: 280000,
      message: 'Payment verified successfully',
    })

    renderPayosReturn('?orderCode=1734760000123&cancel=false')

    expect(await screen.findByText('Thanh toán PayOS hoàn tất')).toBeTruthy()
    expect(
      screen.getByText(/Giao dịch VietQR đã được xác thực thành công với PayOS/i),
    ).toBeTruthy()
    expect(screen.queryByText('Payment verified successfully')).toBeNull()
    expect(screen.getByRole('note').textContent).toMatch(/PayOS/i)
  })

  it('renders localized Vietnamese copy on CANCELLED and EXPIRED statuses', async () => {
    vi.spyOn(paymentApi, 'verifyPayosReturn').mockResolvedValueOnce({
      verified: true,
      success: false,
      status: 'CANCELLED',
      orderCode: 'ORD-20261219-ABC123',
      bookingCode: null,
      txnRef: '1734760000124',
      amount: 280000,
      message: 'Payment failed or cancelled (CANCELLED)',
    })

    renderPayosReturn('?orderCode=1734760000124&cancel=true')

    expect(await screen.findByText('Giao dịch PayOS đã bị hủy')).toBeTruthy()
    expect(screen.queryByText(/Payment failed or cancelled/i)).toBeNull()

    cleanup()

    vi.spyOn(paymentApi, 'verifyPayosReturn').mockResolvedValueOnce({
      verified: true,
      success: false,
      status: 'EXPIRED',
      orderCode: 'ORD-20261219-ABC124',
      bookingCode: null,
      txnRef: '1734760000125',
      amount: 280000,
      message: 'Payment failed or cancelled (EXPIRED)',
    })

    renderPayosReturn('?orderCode=1734760000125')

    expect(await screen.findByText('Giao dịch PayOS đã hết hạn')).toBeTruthy()
  })

  it('renders localized Vietnamese copy on PENDING status', async () => {
    vi.spyOn(paymentApi, 'verifyPayosReturn').mockResolvedValueOnce({
      verified: true,
      success: false,
      status: 'PENDING',
      orderCode: 'ORD-20261219-ABC125',
      bookingCode: null,
      txnRef: '1734760000126',
      amount: 280000,
      message: 'Payment status is PENDING',
    })

    renderPayosReturn('?orderCode=1734760000126')

    expect(await screen.findByText('Giao dịch PayOS đang chờ xử lý')).toBeTruthy()
    expect(screen.queryByText('Payment status is PENDING')).toBeNull()
  })

  it('renders localized Vietnamese copy when transaction is NOT_FOUND or unverified', async () => {
    vi.spyOn(paymentApi, 'verifyPayosReturn').mockResolvedValueOnce({
      verified: false,
      success: false,
      status: 'NOT_FOUND',
      orderCode: null,
      bookingCode: null,
      txnRef: '999999999',
      amount: null,
      message: 'Payment transaction not found',
    })

    renderPayosReturn('?orderCode=999999999')

    expect(await screen.findByText('Không tìm thấy giao dịch PayOS')).toBeTruthy()
    expect(screen.queryByText('Payment transaction not found')).toBeNull()
  })

  it('renders booking link to /bookings/:code when bookingCode is returned', async () => {
    vi.spyOn(paymentApi, 'verifyPayosReturn').mockResolvedValueOnce({
      verified: true,
      success: true,
      status: 'PAID',
      orderCode: null,
      bookingCode: 'BK-20261219-SPA01',
      txnRef: '1734760000127',
      amount: 150000,
      message: 'Payment verified successfully',
    })

    renderPayosReturn('?orderCode=1734760000127&cancel=false')

    expect(await screen.findByText('Thanh toán PayOS hoàn tất')).toBeTruthy()
    expect(screen.getByText('BK-20261219-SPA01')).toBeTruthy()
    const bookingLink = screen.getByRole('link', { name: /Xem chi tiết lịch hẹn/i })
    expect(bookingLink.getAttribute('href')).toBe('/bookings/BK-20261219-SPA01')
  })
})
