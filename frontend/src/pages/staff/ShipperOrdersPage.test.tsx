import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { orderApi } from '../../lib/orderApi'
import { useAuthStore } from '../../stores/authStore'
import type { OrderDetailResponse, OrderSummaryResponse } from '../../types/commerce'
import { ShipperOrdersPage } from './ShipperOrdersPage'

const AVAILABLE_ORDERS: OrderSummaryResponse[] = [
  {
    id: 401,
    code: 'MP20261223SHP01',
    status: 'READY_FOR_SHIPPING',
    paymentMethod: 'COD',
    paymentStatus: 'PENDING',
    total: 350000,
    itemCount: 2,
    receiverName: 'Lê Minh Khang',
    receiverPhone: '0909123456',
    shipperId: null,
    shipperName: null,
    createdAt: '2026-12-23T06:00:00Z',
  },
]

const MINE_ORDERS: OrderSummaryResponse[] = [
  {
    id: 402,
    code: 'MP20261223SHP02',
    status: 'SHIPPING',
    paymentMethod: 'COD',
    paymentStatus: 'PENDING',
    total: 480000,
    itemCount: 1,
    receiverName: 'Phạm Thảo Vy',
    receiverPhone: '0918765432',
    shipperId: 9,
    shipperName: 'Nguyễn Shipper',
    createdAt: '2026-12-23T06:30:00Z',
  },
  {
    id: 403,
    code: 'MP20261223SHP03',
    status: 'COMPLETED',
    paymentMethod: 'PAYOS',
    paymentStatus: 'PAID',
    total: 620000,
    itemCount: 1,
    receiverName: 'Hoàng Gia Huy',
    receiverPhone: '0988111222',
    shipperId: 9,
    shipperName: 'Nguyễn Shipper',
    createdAt: '2026-12-23T05:00:00Z',
  },
]

const DETAIL_READY: OrderDetailResponse = {
  id: 401,
  code: 'MP20261223SHP01',
  status: 'READY_FOR_SHIPPING',
  paymentMethod: 'COD',
  paymentStatus: 'PENDING',
  subtotal: 320000,
  shippingFee: 30000,
  discount: 0,
  total: 350000,
  receiverName: 'Lê Minh Khang',
  receiverPhone: '0909123456',
  shippingAddress: '45 Lê Lợi, Quận 1, TP.HCM',
  note: 'Giao giờ hành chính',
  canCancel: false,
  latestPaymentId: null,
  latestPaymentTxnRef: null,
  latestPaymentStatus: null,
  shipperId: null,
  shipperName: null,
  shipperAssignedAt: null,
  deliveredAt: null,
  items: [
    {
      id: 11,
      variantId: 2001,
      productName: 'Cát vệ sinh Mochi',
      variantName: 'Túi 5L',
      sku: 'MOCHI-CAT-5L',
      unitPrice: 160000,
      quantity: 2,
      lineTotal: 320000,
    },
  ],
  createdAt: '2026-12-23T06:00:00Z',
  updatedAt: '2026-12-23T06:15:00Z',
}

const DETAIL_SHIPPING_COD: OrderDetailResponse = {
  ...DETAIL_READY,
  id: 402,
  code: 'MP20261223SHP02',
  status: 'SHIPPING',
  paymentMethod: 'COD',
  paymentStatus: 'PENDING',
  subtotal: 450000,
  shippingFee: 30000,
  total: 480000,
  receiverName: 'Phạm Thảo Vy',
  receiverPhone: '0918765432',
  shippingAddress: '88 Hai Bà Trưng, Quận 3, TP.HCM',
  note: null,
  shipperId: 9,
  shipperName: 'Nguyễn Shipper',
  shipperAssignedAt: '2026-12-23T07:00:00Z',
}

function setShipperAuth(role: 'SHIPPER' | 'ADMIN' = 'SHIPPER') {
  useAuthStore.getState().setAuth({
    accessToken: 'jwt-shipper',
    refreshToken: 'rt-shipper',
    expiresInSeconds: 900,
    user: {
      id: 9,
      email: 'shipper@petcare.local',
      fullName: 'Nguyễn Shipper',
      phone: '0909000111',
      avatarUrl: null,
      role,
      status: 'ACTIVE',
    },
  })
}

function renderShipperOrdersPage(initialEntry = '/shipper/orders') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <ShipperOrdersPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('ShipperOrdersPage', () => {
  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('renders available READY_FOR_SHIPPING orders, opens detail via ?code=, and calls acceptShipperOrder', async () => {
    setShipperAuth('SHIPPER')
    const listSpy = vi.spyOn(orderApi, 'listShipperOrders').mockResolvedValue({
      items: AVAILABLE_ORDERS,
      meta: { page: 0, size: 20, total: 1 },
    })
    const getSpy = vi.spyOn(orderApi, 'getShipperOrder').mockResolvedValueOnce(DETAIL_READY)
    const acceptSpy = vi.spyOn(orderApi, 'acceptShipperOrder').mockResolvedValueOnce({
      ...DETAIL_READY,
      status: 'SHIPPING',
      shipperId: 9,
      shipperName: 'Nguyễn Shipper',
      shipperAssignedAt: '2026-12-23T07:05:00Z',
    })

    renderShipperOrdersPage('/shipper/orders?code=MP20261223SHP01')

    expect(await screen.findByText('Kênh giao hàng (Shipper)')).toBeTruthy()
    await waitFor(() => {
      expect(listSpy).toHaveBeenCalledWith({
        scope: 'AVAILABLE',
        status: '',
        q: '',
        page: 0,
        size: 20,
      })
      expect(getSpy).toHaveBeenCalledWith('MP20261223SHP01')
    })

    expect(await screen.findByText(/45 Lê Lợi, Quận 1, TP.HCM/)).toBeTruthy()
    expect(screen.getByText(/Thu hộ COD:/)).toBeTruthy()
    const telLink = screen.getByRole('link', { name: /0909123456/ }) as HTMLAnchorElement
    expect(telLink.getAttribute('href')).toBe('tel:0909123456')

    const acceptBtn = screen.getByRole('button', { name: /Nhận đơn giao/i })
    fireEvent.click(acceptBtn)

    await waitFor(() => {
      expect(acceptSpy).toHaveBeenCalledWith('MP20261223SHP01')
    })
    expect(await screen.findByRole('status')).toBeTruthy()
    expect(await screen.findByRole('button', { name: /Xác nhận đã giao hàng/i })).toBeTruthy()
  })

  it('switches to Đơn của tôi, displays COD amount, and completes delivery via completeShipperOrder', async () => {
    setShipperAuth('SHIPPER')
    const listSpy = vi
      .spyOn(orderApi, 'listShipperOrders')
      .mockImplementation(async (params = {}) => {
        if (params.scope === 'MINE') {
          const filtered = params.status
            ? MINE_ORDERS.filter((o) => o.status === params.status)
            : MINE_ORDERS
          return {
            items: filtered,
            meta: { page: 0, size: 20, total: filtered.length },
          }
        }
        return {
          items: AVAILABLE_ORDERS,
          meta: { page: 0, size: 20, total: 1 },
        }
      })

    const getSpy = vi
      .spyOn(orderApi, 'getShipperOrder')
      .mockResolvedValueOnce(DETAIL_SHIPPING_COD)
    const completeSpy = vi.spyOn(orderApi, 'completeShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      status: 'COMPLETED',
      paymentStatus: 'PAID',
      deliveredAt: '2026-12-23T08:00:00Z',
    })

    renderShipperOrdersPage()
    expect(await screen.findByText('MP20261223SHP01')).toBeTruthy()

    // Switch to "Đơn của tôi"
    fireEvent.click(screen.getByRole('button', { name: /Đơn của tôi/i }))
    await waitFor(() => {
      expect(listSpy).toHaveBeenCalledWith({
        scope: 'MINE',
        status: '',
        q: '',
        page: 0,
        size: 20,
      })
    })
    expect(await screen.findByText('MP20261223SHP02')).toBeTruthy()
    expect(screen.getByText('MP20261223SHP03')).toBeTruthy()

    // Filter MINE orders by "Đang giao hàng"
    fireEvent.click(screen.getByRole('button', { name: /^Đang giao hàng$/i }))
    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({
        scope: 'MINE',
        status: 'SHIPPING',
        q: '',
        page: 0,
        size: 20,
      })
    })

    // Open detail of COD order & complete delivery
    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))
    await waitFor(() => {
      expect(getSpy).toHaveBeenCalledWith('MP20261223SHP02')
    })
    expect(await screen.findByText(/Thu hộ COD:/)).toBeTruthy()
    expect(screen.getByText(/88 Hai Bà Trưng, Quận 3, TP.HCM/)).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Xác nhận đã giao hàng/i }))
    await waitFor(() => {
      expect(completeSpy).toHaveBeenCalledWith('MP20261223SHP02')
    })

    const statusBanner = await screen.findByRole('status')
    expect(statusBanner.textContent).toMatch(/COD/i)
    expect(screen.queryByRole('button', { name: /Xác nhận đã giao hàng/i })).toBeNull()
  })

  it('shows 0 ₫ thu hộ for paid PayOS orders and passes search query q', async () => {
    setShipperAuth('ADMIN')
    const listSpy = vi.spyOn(orderApi, 'listShipperOrders').mockResolvedValue({
      items: [MINE_ORDERS[1]],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      id: 403,
      code: 'MP20261223SHP03',
      status: 'COMPLETED',
      paymentMethod: 'PAYOS',
      paymentStatus: 'PAID',
      total: 620000,
    })

    renderShipperOrdersPage()
    fireEvent.click(await screen.findByRole('button', { name: /Đơn của tôi/i }))
    fireEvent.change(screen.getByLabelText(/Tìm kiếm đơn giao hàng/i), {
      target: { value: '0988111222' },
    })

    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({
        scope: 'MINE',
        status: '',
        q: '0988111222',
        page: 0,
        size: 20,
      })
    })

    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))
    expect(await screen.findByText(/Đã thanh toán PayOS \(0 ₫ thu hộ\)/i)).toBeTruthy()
  })

  it('validates failure reason, supports quick chips, and submits failShipperOrder on SHIPPING orders', async () => {
    setShipperAuth('SHIPPER')
    vi.spyOn(orderApi, 'listShipperOrders').mockResolvedValue({
      items: [MINE_ORDERS[0]],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getShipperOrder').mockResolvedValueOnce(DETAIL_SHIPPING_COD)
    const failSpy = vi.spyOn(orderApi, 'failShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      status: 'DELIVERY_FAILED',
      deliveryFailureReason: 'Khách không có nhà',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 1,
    })

    renderShipperOrdersPage()
    fireEvent.click(await screen.findByRole('button', { name: /Đơn của tôi/i }))
    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))

    const reportBtn = await screen.findByRole('button', { name: /Báo giao thất bại/i })
    fireEvent.click(reportBtn)

    // Empty reason validation
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận giao thất bại/i }))
    expect(await screen.findByText(/Vui lòng nhập lý do giao không thành công/i)).toBeTruthy()
    expect(failSpy).not.toHaveBeenCalled()

    // Select quick chip and submit
    fireEvent.click(screen.getByRole('button', { name: 'Khách không có nhà' }))
    const reasonInput = screen.getByLabelText(/Lý do giao không thành công/i) as HTMLInputElement
    expect(reasonInput.value).toBe('Khách không có nhà')

    fireEvent.click(screen.getByRole('button', { name: /Xác nhận giao thất bại/i }))
    await waitFor(() => {
      expect(failSpy).toHaveBeenCalledWith('MP20261223SHP02', 'Khách không có nhà')
    })

    expect(await screen.findByText(/Số lần giao thất bại: 1/i)).toBeTruthy()
    expect(screen.getByRole('button', { name: /Giao lại đơn hàng/i })).toBeTruthy()
  })

  it('filters MINE by Giao thất bại and calls redeliverShipperOrder on DELIVERY_FAILED orders', async () => {
    setShipperAuth('SHIPPER')
    const failedSummary: OrderSummaryResponse = {
      ...MINE_ORDERS[0],
      status: 'DELIVERY_FAILED',
      deliveryFailureReason: 'Khách hẹn giao lại ngày khác',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 2,
    }
    const listSpy = vi.spyOn(orderApi, 'listShipperOrders').mockResolvedValue({
      items: [failedSummary],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      status: 'DELIVERY_FAILED',
      deliveryFailureReason: 'Khách hẹn giao lại ngày khác',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 2,
    })
    const redeliverSpy = vi.spyOn(orderApi, 'redeliverShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      status: 'SHIPPING',
      deliveryFailureReason: 'Khách hẹn giao lại ngày khác',
      deliveryFailedAt: '2026-12-23T08:30:00Z',
      deliveryAttemptCount: 2,
    })

    renderShipperOrdersPage()
    fireEvent.click(await screen.findByRole('button', { name: /Đơn của tôi/i }))
    fireEvent.click(await screen.findByRole('button', { name: /^Giao thất bại$/i }))

    await waitFor(() => {
      expect(listSpy).toHaveBeenLastCalledWith({
        scope: 'MINE',
        status: 'DELIVERY_FAILED',
        q: '',
        page: 0,
        size: 20,
      })
    })

    fireEvent.click(await screen.findByRole('button', { name: /Chi tiết/i }))
    expect(await screen.findByText(/Khách hẹn giao lại ngày khác/)).toBeTruthy()
    expect(screen.getByText(/Số lần giao thất bại: 2/i)).toBeTruthy()

    const listCallsBeforeRedeliver = listSpy.mock.calls.length
    fireEvent.click(screen.getByRole('button', { name: /Giao lại đơn hàng/i }))
    await waitFor(() => {
      expect(redeliverSpy).toHaveBeenCalledWith('MP20261223SHP02')
    })

    const statusBanner = await screen.findByRole('status')
    expect(statusBanner.textContent).toMatch(/Đã chuyển đơn hàng MP20261223SHP02 sang giao lại\./)
    await waitFor(() => {
      expect(listSpy.mock.calls.length).toBeGreaterThan(listCallsBeforeRedeliver)
    })
  })

  it('renders live tracking map for SHIPPING order and pushes GPS location via updateShipperLocation', async () => {
    setShipperAuth('SHIPPER')
    vi.spyOn(orderApi, 'listShipperOrders').mockResolvedValue({
      items: [MINE_ORDERS[0]],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      shippingLat: 10.782,
      shippingLng: 106.698,
    })
    const locationSpy = vi.spyOn(orderApi, 'updateShipperLocation').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      shippingLat: 10.782,
      shippingLng: 106.698,
      shipperLat: 10.7795,
      shipperLng: 106.7001,
      shipperLocationUpdatedAt: '2026-12-23T07:10:00Z',
    })

    const watchSpy = vi.fn(() => 77)
    const clearSpy = vi.fn()
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: {
        getCurrentPosition: (ok: PositionCallback) =>
          ok({
            coords: { latitude: 10.7795, longitude: 106.7001 },
          } as GeolocationPosition),
        watchPosition: watchSpy,
        clearWatch: clearSpy,
      },
    })

    renderShipperOrdersPage('/shipper/orders?code=MP20261223SHP02')

    expect(await screen.findByTestId('shipper-order-tracking-map')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /Bật chia sẻ vị trí GPS/i }))

    await waitFor(() => {
      expect(locationSpy).toHaveBeenCalledWith('MP20261223SHP02', {
        latitude: 10.7795,
        longitude: 106.7001,
      })
    })
    expect(await screen.findByText(/Vị trí Shipper: 10\.77950, 106\.70010/)).toBeTruthy()
  })

  it('displays OSRM turn-by-turn directions, Google Maps link, and advances route step with road name', async () => {
    setShipperAuth('SHIPPER')
    vi.spyOn(orderApi, 'listShipperOrders').mockResolvedValue({
      items: [MINE_ORDERS[0]],
      meta: { page: 0, size: 20, total: 1 },
    })
    vi.spyOn(orderApi, 'getShipperOrder').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      shippingLat: 10.782,
      shippingLng: 106.698,
      shipperLat: 10.7769,
      shipperLng: 106.7009,
    })
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        code: 'Ok',
        routes: [
          {
            distance: 1200,
            duration: 240,
            geometry: {
              coordinates: [
                [106.7009, 10.7769],
                [106.699, 10.7795],
                [106.698, 10.782],
              ],
            },
            legs: [
              {
                steps: [
                  {
                    distance: 500,
                    duration: 90,
                    name: 'Đường Nguyễn Huệ',
                    maneuver: { type: 'depart', location: [106.7009, 10.7769] },
                  },
                  {
                    distance: 700,
                    duration: 150,
                    name: 'Đường Hai Bà Trưng',
                    maneuver: { type: 'turn', modifier: 'left', location: [106.699, 10.7795] },
                  },
                ],
              },
            ],
          },
        ],
      }),
    } as Response)

    const locationSpy = vi.spyOn(orderApi, 'updateShipperLocation').mockResolvedValueOnce({
      ...DETAIL_SHIPPING_COD,
      shippingLat: 10.782,
      shippingLng: 106.698,
      shipperLat: 10.7795,
      shipperLng: 106.699,
      shipperCurrentRoad: 'Đường Hai Bà Trưng',
      shipperLocationUpdatedAt: '2026-12-23T07:12:00Z',
    })

    renderShipperOrdersPage('/shipper/orders?code=MP20261223SHP02')

    expect(await screen.findByTestId('osrm-directions-panel')).toBeTruthy()
    expect(screen.getByText(/Rẽ trái vào Đường Hai Bà Trưng/)).toBeTruthy()
    const gmapsLink = screen.getByRole('link', { name: /Mở Google Maps/i }) as HTMLAnchorElement
    expect(gmapsLink.getAttribute('href')).toContain('https://www.google.com/maps/dir/')

    fireEvent.click(screen.getByRole('button', { name: /Đi chặng tiếp theo/i }))
    await waitFor(() => {
      expect(locationSpy).toHaveBeenCalledWith('MP20261223SHP02', {
        latitude: 10.7795,
        longitude: 106.699,
        currentRoad: 'Đường Hai Bà Trưng',
      })
    })
  })
})
