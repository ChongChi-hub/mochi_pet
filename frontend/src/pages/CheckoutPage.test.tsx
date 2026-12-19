import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { browserNavigation, userApi } from '../lib/api'
import { cartApi } from '../lib/cartApi'
import { orderApi } from '../lib/orderApi'
import { paymentApi } from '../lib/paymentApi'
import { useAuthStore } from '../stores/authStore'
import type { AddressItem } from '../types/auth'
import type { CartResponse, OrderDetailResponse } from '../types/commerce'
import { CheckoutPage } from './CheckoutPage'
import { VnpayReturnPage } from './VnpayReturnPage'

const SAMPLE_ADDRESSES: AddressItem[] = [
  {
    id: 51,
    receiverName: 'Nguyễn Văn An',
    phone: '0901234567',
    province: 'TP.HCM',
    district: 'Quận 1',
    ward: 'Phường Bến Nghé',
    street: '12 Nguyễn Huệ',
    isDefault: true,
  },
]

const SAMPLE_CART_UNDER_500K: CartResponse = {
  items: [
    {
      id: 11,
      variantId: 1001,
      productId: 101,
      productName: 'Hạt Royal Canin Puppy',
      productSlug: 'hat-royal-canin-puppy',
      variantName: 'Gói 1kg',
      sku: 'RC-PUP-1KG',
      unitPrice: 280000,
      quantity: 1,
      stockQty: 5,
      lineTotal: 280000,
      imageUrl: null,
      available: true,
    },
  ],
  totalQuantity: 1,
  subtotal: 280000,
}

const SAMPLE_ORDER_DETAIL: OrderDetailResponse = {
  id: 201,
  code: 'MP20261219ABC123',
  status: 'CONFIRMED',
  paymentMethod: 'COD',
  paymentStatus: 'PENDING',
  subtotal: 280000,
  shippingFee: 30000,
  discount: 0,
  total: 310000,
  receiverName: 'Nguyễn Văn An',
  receiverPhone: '0901234567',
  shippingAddress: '12 Nguyễn Huệ, Phường Bến Nghé, Quận 1, TP.HCM',
  note: 'Giao giờ hành chính',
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

function setCustomerAuth() {
  useAuthStore.getState().setAuth({
    accessToken: 'jwt-customer',
    refreshToken: 'rt-customer',
    expiresInSeconds: 900,
    user: {
      id: 10,
      email: 'customer@petcare.local',
      fullName: 'Nguyễn Văn An',
      phone: '0901234567',
      avatarUrl: null,
      role: 'CUSTOMER',
      status: 'ACTIVE',
    },
  })
}

function renderCheckout(initialEntry = '/checkout') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return {
    client,
    ...render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={[initialEntry]}>
          <Routes>
            <Route path="/checkout" element={<CheckoutPage />} />
            <Route path="/orders/:code" element={<div>Chi tiết đơn hàng vừa đặt</div>} />
            <Route path="/orders" element={<div>Danh sách đơn hàng</div>} />
            <Route path="/payment/vnpay-return" element={<VnpayReturnPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    ),
  }
}

describe('CheckoutPage & VnpayReturnPage', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('submits COD checkout with saved default address, invalidates queries, and navigates to /orders/:code', async () => {
    setCustomerAuth()
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce(SAMPLE_CART_UNDER_500K)
    vi.spyOn(userApi, 'listAddresses').mockResolvedValueOnce(SAMPLE_ADDRESSES)
    const checkoutSpy = vi.spyOn(orderApi, 'checkout').mockResolvedValueOnce(SAMPLE_ORDER_DETAIL)

    const { client } = renderCheckout()
    const invalidateSpy = vi.spyOn(client, 'invalidateQueries')

    await screen.findByText(/12 Nguyễn Huệ/i)
    expect(screen.getByText('30.000 ₫')).toBeTruthy()
    expect(screen.getByText('310.000 ₫')).toBeTruthy()

    fireEvent.change(screen.getByLabelText(/Ghi chú đơn hàng/i), {
      target: { value: 'Giao giờ hành chính' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Đặt hàng/i }))

    await waitFor(() => {
      expect(checkoutSpy).toHaveBeenCalledWith({
        addressId: 51,
        paymentMethod: 'COD',
        note: 'Giao giờ hành chính',
      })
    })
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['cart'] })
    expect(invalidateSpy).toHaveBeenCalledWith({ queryKey: ['orders'] })
    await screen.findByText('Chi tiết đơn hàng vừa đặt')
  })

  it('supports manual shipping input + VNPAY checkout and redirects via browserNavigation.assign', async () => {
    setCustomerAuth()
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce({
      ...SAMPLE_CART_UNDER_500K,
      subtotal: 560000,
    })
    vi.spyOn(userApi, 'listAddresses').mockResolvedValueOnce([])
    const checkoutSpy = vi.spyOn(orderApi, 'checkout').mockResolvedValueOnce({
      ...SAMPLE_ORDER_DETAIL,
      status: 'PENDING_PAYMENT',
      paymentMethod: 'VNPAY',
      shippingFee: 0,
      total: 560000,
    })
    const vnpaySpy = vi.spyOn(paymentApi, 'createVnpayUrl').mockResolvedValueOnce({
      paymentUrl: 'https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_TxnRef=TXN1',
      txnRef: 'TXN1',
      amount: 560000,
      orderCode: 'MP20261219ABC123',
    })
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    renderCheckout()
    await screen.findByText(/Miễn phí/i)

    fireEvent.change(screen.getByLabelText(/Tên người nhận/i), {
      target: { value: 'Trần Bình' },
    })
    fireEvent.change(screen.getByLabelText(/Số điện thoại nhận hàng/i), {
      target: { value: '0912345678' },
    })
    fireEvent.change(screen.getByLabelText(/Địa chỉ giao hàng/i), {
      target: { value: '99 Lê Lợi, Quận 1, TP.HCM' },
    })
    fireEvent.click(screen.getByRole('radio', { name: /VNPay/i }))
    fireEvent.click(screen.getByRole('button', { name: /Đặt hàng/i }))

    await waitFor(() => {
      expect(checkoutSpy).toHaveBeenCalledWith({
        receiverName: 'Trần Bình',
        receiverPhone: '0912345678',
        shippingAddress: '99 Lê Lợi, Quận 1, TP.HCM',
        paymentMethod: 'VNPAY',
        note: undefined,
      })
      expect(vnpaySpy).toHaveBeenCalledWith('MP20261219ABC123')
      expect(assignSpy).toHaveBeenCalledWith(
        'https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?vnp_TxnRef=TXN1',
      )
    })
  })

  it('displays Vietnamese out-of-stock alert when checkout returns 409 OUT_OF_STOCK', async () => {
    setCustomerAuth()
    vi.spyOn(cartApi, 'getCart').mockResolvedValueOnce(SAMPLE_CART_UNDER_500K)
    vi.spyOn(userApi, 'listAddresses').mockResolvedValueOnce(SAMPLE_ADDRESSES)

    const config = {} as InternalAxiosRequestConfig
    const response: AxiosResponse = {
      status: 409,
      statusText: 'Conflict',
      headers: {},
      config,
      data: {
        success: false,
        error: { code: 'OUT_OF_STOCK', message: 'Insufficient stock', details: [] },
      },
    }
    vi.spyOn(orderApi, 'checkout').mockRejectedValueOnce(
      new AxiosError('Conflict', '409', config, null, response),
    )

    renderCheckout()
    await screen.findByText(/12 Nguyễn Huệ/i)
    fireEvent.click(screen.getByRole('button', { name: /Đặt hàng/i }))

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toMatch(/không đủ tồn kho/i)
  })

  it('renders VnpayReturnPage by forwarding location.search and showing display-only IPN notice', async () => {
    const verifySpy = vi.spyOn(paymentApi, 'verifyVnpayReturn').mockResolvedValueOnce({
      verified: true,
      success: true,
      orderCode: 'MP20261219ABC123',
      txnRef: 'TXN999',
      amount: 560000,
      responseCode: '00',
      message: 'Giao dịch thành công',
    })

    renderCheckout('/payment/vnpay-return?vnp_ResponseCode=00&vnp_TxnRef=TXN999')

    await waitFor(() => {
      expect(verifySpy).toHaveBeenCalledWith('?vnp_ResponseCode=00&vnp_TxnRef=TXN999')
    })

    expect(await screen.findByText(/MP20261219ABC123/)).toBeTruthy()
    expect(screen.getByRole('note').textContent).toMatch(/IPN/i)
    const detailLink = screen.getByRole('link', { name: /Xem chi tiết đơn hàng/i })
    expect(detailLink.getAttribute('href')).toBe('/orders/MP20261219ABC123')
  })
})
