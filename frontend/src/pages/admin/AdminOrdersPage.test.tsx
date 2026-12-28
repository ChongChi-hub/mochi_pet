import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { orderApi } from '../../lib/orderApi'
import { paymentApi } from '../../lib/paymentApi'
import { useAuthStore } from '../../stores/authStore'
import type { OrderDetailResponse, OrderSummaryResponse } from '../../types/commerce'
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

function renderAdminOrdersPage(initialEntry = '/admin/orders') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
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

  it('displays VietQR image when latestRefundBankInfo is present and warning when missing', async () => {
    setStaffRole('ADMIN')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: SAMPLE_ADMIN_ORDERS,
      meta: { page: 0, size: 20, total: 2 },
    })
    vi.spyOn(orderApi, 'getAdminOrder')
      .mockResolvedValueOnce({
        ...DETAIL_REFUND_PENDING,
        code: 'MP20261219ADM01',
        latestRefundBankInfo: {
          bankCode: '970436',
          bankName: 'Vietcombank',
          accountNumber: '0123456789',
          accountName: 'NGUYEN VAN AN',
          submittedAt: '2026-12-23T05:00:00Z',
        },
      })
      .mockResolvedValueOnce({
        ...DETAIL_REFUND_PENDING,
        latestRefundBankInfo: null,
      })

    renderAdminOrdersPage()
    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })

    // Case 1: refundBankInfo exists -> VietQR img rendered
    fireEvent.click(detailBtns[0])
    const qrImg = (await screen.findByAltText(/Mã VietQR hoàn tiền/i)) as HTMLImageElement
    expect(qrImg.src).toContain('https://img.vietqr.io/image/970436-0123456789-compact2.png')
    expect(qrImg.src).toContain('amount=560000')
    expect(screen.getByRole('button', { name: /Sao chép STK/i })).toBeTruthy()
    expect(screen.getByText(/HOAN TIEN MP20261219ADM01/)).toBeTruthy()

    // Case 2: refundBankInfo missing -> warning shown, no QR img
    fireEvent.click(detailBtns[1])
    const warning = await screen.findByRole('alert')
    expect(warning.textContent).toMatch(/chưa cung cấp thông tin tài khoản ngân hàng/i)
    expect(screen.queryByAltText(/Mã VietQR hoàn tiền/i)).toBeNull()
  })

  it('advances PROCESSING -> READY_FOR_SHIPPING for SALES and hides Giao hàng / Hoàn thành from SALES', async () => {
    setStaffRole('SALES')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: [
        { ...SAMPLE_ADMIN_ORDERS[0], status: 'PROCESSING' },
        { ...SAMPLE_ADMIN_ORDERS[1], code: 'MP20261219SHP03', status: 'SHIPPING' },
      ],
      meta: { page: 0, size: 20, total: 2 },
    })
    vi.spyOn(orderApi, 'getAdminOrder')
      .mockResolvedValueOnce({ ...DETAIL_CONFIRMED, status: 'PROCESSING' })
      .mockResolvedValueOnce({
        ...DETAIL_CONFIRMED,
        id: 303,
        code: 'MP20261219SHP03',
        status: 'SHIPPING',
        shipperId: 12,
        shipperName: 'Trần Shipper',
        shipperAssignedAt: '2026-12-19T12:00:00Z',
      })
    const updateStatusSpy = vi
      .spyOn(orderApi, 'updateAdminOrderStatus')
      .mockResolvedValueOnce({ ...DETAIL_CONFIRMED, status: 'READY_FOR_SHIPPING' })

    renderAdminOrdersPage()
    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })

    // Open PROCESSING order as SALES
    fireEvent.click(detailBtns[0])
    const readyBtn = await screen.findByRole('button', {
      name: /Chuẩn bị xong \(Chờ Shipper\)/i,
    })
    expect(screen.queryByRole('button', { name: /^Giao hàng$/i })).toBeNull()
    expect(screen.queryByRole('button', { name: /^Hoàn thành$/i })).toBeNull()

    fireEvent.click(readyBtn)
    await waitFor(() => {
      expect(updateStatusSpy).toHaveBeenCalledWith(
        'MP20261219ADM01',
        'READY_FOR_SHIPPING',
      )
    })

    // After transitioning to READY_FOR_SHIPPING, SALES sees note & Hủy đơn, still NO Giao hàng
    expect(
      await screen.findByText(/Đơn hàng đã đóng gói xong, đang chờ nhân viên giao hàng \(SHIPPER\) tiếp nhận/i),
    ).toBeTruthy()
    expect(screen.getByRole('button', { name: /Hủy đơn/i })).toBeTruthy()
    expect(screen.queryByRole('button', { name: /^Giao hàng$/i })).toBeNull()

    // Open SHIPPING order as SALES -> displays shipperName, NO Hoàn thành button
    fireEvent.click(detailBtns[1])
    expect(await screen.findByText(/Trần Shipper/)).toBeTruthy()
    expect(screen.queryByRole('button', { name: /^Hoàn thành$/i })).toBeNull()
  })

  it('allows ADMIN to trigger Giao hàng on READY_FOR_SHIPPING and Hoàn thành on SHIPPING', async () => {
    setStaffRole('ADMIN')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: [{ ...SAMPLE_ADMIN_ORDERS[0], status: 'READY_FOR_SHIPPING' }],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getAdminOrder').mockResolvedValueOnce({
      ...DETAIL_CONFIRMED,
      status: 'READY_FOR_SHIPPING',
    })
    const updateStatusSpy = vi
      .spyOn(orderApi, 'updateAdminOrderStatus')
      .mockResolvedValueOnce({ ...DETAIL_CONFIRMED, status: 'SHIPPING' })
      .mockResolvedValueOnce({ ...DETAIL_CONFIRMED, status: 'COMPLETED' })

    renderAdminOrdersPage()
    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))

    const shipBtn = await screen.findByRole('button', { name: /^Giao hàng$/i })
    fireEvent.click(shipBtn)
    await waitFor(() => {
      expect(updateStatusSpy).toHaveBeenCalledWith('MP20261219ADM01', 'SHIPPING')
    })

    const completeBtn = await screen.findByRole('button', { name: /^Hoàn thành$/i })
    fireEvent.click(completeBtn)
    await waitFor(() => {
      expect(updateStatusSpy).toHaveBeenCalledWith('MP20261219ADM01', 'COMPLETED')
    })
  })

  it('auto-opens order detail panel when navigated with ?code= from notification', async () => {
    setStaffRole('ADMIN')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: SAMPLE_ADMIN_ORDERS,
      meta: { page: 0, size: 20, total: 2 },
    })
    const getDetailSpy = vi.spyOn(orderApi, 'getAdminOrder').mockResolvedValueOnce({
      ...DETAIL_REFUND_PENDING,
      latestRefundBankInfo: {
        bankCode: '970436',
        bankName: 'Vietcombank',
        accountNumber: '0123456789',
        accountName: 'NGUYEN VAN AN',
        submittedAt: '2026-12-23T05:00:00Z',
      },
    })

    renderAdminOrdersPage('/admin/orders?code=MP20261219REF02')

    await waitFor(() => {
      expect(getDetailSpy).toHaveBeenCalledWith('MP20261219REF02')
    })
    expect(await screen.findByAltText(/Mã VietQR hoàn tiền/i)).toBeTruthy()
  })

  it('shows DELIVERY_FAILED reason, allows Hủy & Hoàn kho for SALES while hiding Giao lại, and shows Giao lại for ADMIN', async () => {
    setStaffRole('SALES')
    const failedSummary: OrderSummaryResponse = {
      ...SAMPLE_ADMIN_ORDERS[0],
      status: 'DELIVERY_FAILED',
      deliveryFailureReason: 'Khách không có nhà',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 2,
    }
    const failedDetail: OrderDetailResponse = {
      ...DETAIL_CONFIRMED,
      status: 'DELIVERY_FAILED',
      deliveryFailureReason: 'Khách không có nhà',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 2,
    }

    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: [failedSummary],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getAdminOrder').mockResolvedValue(failedDetail)
    const updateStatusSpy = vi
      .spyOn(orderApi, 'updateAdminOrderStatus')
      .mockResolvedValueOnce({ ...failedDetail, status: 'CANCELLED' })
      .mockResolvedValueOnce({ ...failedDetail, status: 'SHIPPING' })

    const { unmount } = renderAdminOrdersPage()
    const statusSelect = screen.getByLabelText(/Lọc trạng thái đơn hàng/i)
    expect(statusSelect.textContent).toContain('Giao không thành công')

    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))
    expect(await screen.findByText(/Khách không có nhà/)).toBeTruthy()
    expect(screen.getByText(/Số lần giao thất bại: 2/i)).toBeTruthy()
    expect(
      screen.getByText(/Có thể giao lại \(Shipper\/Admin\) hoặc bấm Hủy & Hoàn kho/i),
    ).toBeTruthy()

    expect(screen.queryByRole('button', { name: /^Giao lại$/i })).toBeNull()
    const cancelRestoreBtn = screen.getByRole('button', { name: /Hủy & Hoàn kho/i })
    fireEvent.click(cancelRestoreBtn)
    await waitFor(() => {
      expect(updateStatusSpy).toHaveBeenCalledWith('MP20261219ADM01', 'CANCELLED')
    })

    unmount()
    setStaffRole('ADMIN')
    renderAdminOrdersPage()
    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))

    expect(await screen.findByRole('button', { name: /Hủy & Hoàn kho/i })).toBeTruthy()
    const redeliverBtn = screen.getByRole('button', { name: /^Giao lại$/i })
    fireEvent.click(redeliverBtn)
    await waitFor(() => {
      expect(updateStatusSpy).toHaveBeenCalledWith('MP20261219ADM01', 'SHIPPING')
    })
  })

  it('highlights CONFIRMED and PROCESSING unprepared orders with soft-red background and badge', async () => {
    setStaffRole('SALES')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: [
        SAMPLE_ADMIN_ORDERS[0],
        {
          ...SAMPLE_ADMIN_ORDERS[1],
          id: 303,
          code: 'MP20261224PROC3',
          status: 'PROCESSING',
        },
        SAMPLE_ADMIN_ORDERS[1],
      ],
      meta: { page: 0, size: 20, total: 3 },
    })

    renderAdminOrdersPage()

    expect(await screen.findByText('MP20261219ADM01')).toBeTruthy()
    expect(screen.getByText('Cần chuẩn bị hàng')).toBeTruthy()
    expect(screen.getByText('Đang chuẩn bị (chưa xong)')).toBeTruthy()

    const confirmedArticle = screen.getByText('MP20261219ADM01').closest('article')
    const processingArticle = screen.getByText('MP20261224PROC3').closest('article')
    const cancelledArticle = screen.getByText('MP20261219REF02').closest('article')

    expect(confirmedArticle?.className).toContain('bg-[#FEF2F2]')
    expect(processingArticle?.className).toContain('bg-[#FEF2F2]')
    expect(cancelledArticle?.className).toContain('bg-white')
    expect(screen.getByText(/2 đơn trong trang này cần chuẩn bị/i)).toBeTruthy()
  })

  it('highlights CANCELLED orders with refundPending in soft-red and displays Cần hoàn tiền badge', async () => {
    setStaffRole('ADMIN')
    vi.spyOn(orderApi, 'listAdminOrders').mockResolvedValue({
      items: [
        {
          ...SAMPLE_ADMIN_ORDERS[1],
          refundPending: true,
        },
        {
          ...SAMPLE_ADMIN_ORDERS[0],
          status: 'COMPLETED',
          refundPending: false,
        },
      ],
      meta: { page: 0, size: 20, total: 2 },
    })

    renderAdminOrdersPage()

    expect(await screen.findByText('MP20261219REF02')).toBeTruthy()
    expect(screen.getByText('Cần hoàn tiền')).toBeTruthy()
    expect(screen.getByText(/1 đơn cần hoàn tiền/i)).toBeTruthy()

    const refundArticle = screen.getByText('MP20261219REF02').closest('article')
    const completedArticle = screen.getByText('MP20261219ADM01').closest('article')
    expect(refundArticle?.className).toContain('bg-[#FEF2F2]')
    expect(completedArticle?.className).toContain('bg-white')
  })
})
