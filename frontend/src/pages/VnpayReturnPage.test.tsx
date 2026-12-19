import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { paymentApi } from '../lib/paymentApi'
import { VnpayReturnPage } from './VnpayReturnPage'

function renderVnpayReturn(search = '?vnp_TxnRef=VNP-1&vnp_ResponseCode=00') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[`/payments/vnpay/return${search}`]}>
        <Routes>
          <Route path="/payments/vnpay/return" element={<VnpayReturnPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('VnpayReturnPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders localized Vietnamese copy on verified successful payment instead of raw English message', async () => {
    vi.spyOn(paymentApi, 'verifyVnpayReturn').mockResolvedValueOnce({
      verified: true,
      success: true,
      orderCode: 'ORD-20261219-ABC123',
      txnRef: 'VNP-ORD-1',
      amount: 280000,
      responseCode: '00',
      message: 'Payment verified successfully',
    })

    renderVnpayReturn('?vnp_TxnRef=VNP-ORD-1&vnp_ResponseCode=00')

    expect(await screen.findByText('Giao dịch VNPay hoàn tất')).toBeTruthy()
    expect(
      screen.getByText(
        'Chữ ký giao dịch hợp lệ. Hệ thống đang đối chiếu kết quả cuối cùng qua IPN từ VNPay.',
      ),
    ).toBeTruthy()
    expect(screen.queryByText('Payment verified successfully')).toBeNull()
  })

  it('renders localized Vietnamese copy on verified failed/cancelled payment with responseCode', async () => {
    vi.spyOn(paymentApi, 'verifyVnpayReturn').mockResolvedValueOnce({
      verified: true,
      success: false,
      orderCode: 'ORD-20261219-ABC123',
      txnRef: 'VNP-ORD-2',
      amount: 280000,
      responseCode: '24',
      message: 'Payment failed or cancelled (code: 24)',
    })

    renderVnpayReturn('?vnp_TxnRef=VNP-ORD-2&vnp_ResponseCode=24')

    expect(await screen.findByText('Giao dịch VNPay chưa thành công')).toBeTruthy()
    expect(
      screen.getByText(
        'Giao dịch chưa hoàn tất hoặc đã bị hủy tại cổng VNPay (mã: 24).',
      ),
    ).toBeTruthy()
    expect(screen.queryByText(/Payment failed or cancelled/i)).toBeNull()
  })

  it('renders localized Vietnamese copy when VNPay signature verification fails', async () => {
    vi.spyOn(paymentApi, 'verifyVnpayReturn').mockResolvedValueOnce({
      verified: false,
      success: false,
      orderCode: null,
      txnRef: 'VNP-ORD-3',
      amount: 280000,
      responseCode: '00',
      message: 'Invalid payment signature',
    })

    renderVnpayReturn('?vnp_TxnRef=VNP-ORD-3&vnp_SecureHash=tampered')

    expect(await screen.findByText('Chữ ký VNPay không hợp lệ')).toBeTruthy()
    expect(
      screen.getByText('Không thể xác thực chữ ký phản hồi từ VNPay.'),
    ).toBeTruthy()
    expect(screen.queryByText('Invalid payment signature')).toBeNull()
  })

  it('renders booking link to /bookings/:code when bookingCode is returned', async () => {
    vi.spyOn(paymentApi, 'verifyVnpayReturn').mockResolvedValueOnce({
      verified: true,
      success: true,
      orderCode: null,
      bookingCode: 'BK-20261219-SPA01',
      txnRef: 'VNP-BK-1',
      amount: 150000,
      responseCode: '00',
      message: 'Payment verified successfully',
    })

    renderVnpayReturn('?vnp_TxnRef=VNP-BK-1&vnp_ResponseCode=00')

    expect(await screen.findByText('Giao dịch VNPay hoàn tất')).toBeTruthy()
    expect(screen.getByText('BK-20261219-SPA01')).toBeTruthy()
    const bookingLink = screen.getByRole('link', { name: /Xem chi tiết lịch hẹn/i })
    expect(bookingLink.getAttribute('href')).toBe('/bookings/BK-20261219-SPA01')
  })
})
