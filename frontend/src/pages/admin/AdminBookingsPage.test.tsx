import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { bookingApi } from '../../lib/bookingApi'
import { paymentApi } from '../../lib/paymentApi'
import { useAuthStore } from '../../stores/authStore'
import type { BookingDetail, BookingSummary, GroomerOption } from '../../types/booking'
import { AdminBookingsPage } from './AdminBookingsPage'

const wsHandlers = vi.hoisted(() => new Map<string, Set<(data: unknown) => void>>())

vi.mock('../../contexts/WebSocketContext', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../../contexts/WebSocketContext')>()
  const React = await import('react')
  return {
    ...actual,
    useWebSocket: () => ({
      connected: true,
      subscribe: vi.fn(() => () => {}),
    }),
    useWebSocketSubscription: (
      destination: string | null | undefined,
      onMessage: (data: unknown) => void,
      enabled = true,
    ) => {
      const cbRef = React.useRef(onMessage)
      cbRef.current = onMessage
      React.useEffect(() => {
        if (!enabled || !destination) {
          return
        }
        let set = wsHandlers.get(destination)
        if (!set) {
          set = new Set()
          wsHandlers.set(destination, set)
        }
        const wrapper = (data: unknown) => cbRef.current(data)
        set.add(wrapper)
        return () => {
          set?.delete(wrapper)
          if (set && set.size === 0) {
            wsHandlers.delete(destination)
          }
        }
      }, [destination, enabled])
    },
  }
})

function emitWs(destination: string, payload: unknown) {
  const set = wsHandlers.get(destination)
  if (!set) {
    return
  }
  for (const handler of [...set]) {
    handler(payload)
  }
}

const SAMPLE_GROOMERS: GroomerOption[] = [
  { id: 31, fullName: 'Minh Anh', email: 'minhanh@petcare.local' },
  { id: 32, fullName: 'Quốc Bảo', email: 'quocbao@petcare.local' },
]

const SAMPLE_ADMIN_BOOKINGS: BookingSummary[] = [
  {
    id: 501,
    code: 'BK-20261220-001',
    status: 'CONFIRMED',
    serviceId: 10,
    serviceName: 'Tắm Spa Thư Giãn',
    serviceType: 'SPA',
    petId: 21,
    petName: 'Mochi',
    groomerId: 31,
    groomerName: 'Minh Anh',
    startTime: '2026-12-20T02:00:00Z',
    endTime: '2026-12-20T03:00:00Z',
    totalAmount: 300000,
    depositAmount: 90000,
    paidAmount: 90000,
    holdExpiresAt: null,
    createdAt: '2026-12-19T10:00:00Z',
  },
  {
    id: 502,
    code: 'BK-20261220-REF',
    status: 'CANCELLED',
    serviceId: 10,
    serviceName: 'Tắm Spa Thư Giãn',
    serviceType: 'SPA',
    petId: 22,
    petName: 'Bơ',
    groomerId: 31,
    groomerName: 'Minh Anh',
    startTime: '2026-12-22T02:00:00Z',
    endTime: '2026-12-22T03:00:00Z',
    totalAmount: 300000,
    depositAmount: 90000,
    paidAmount: 90000,
    holdExpiresAt: null,
    createdAt: '2026-12-19T11:00:00Z',
  },
]

const DETAIL_CONFIRMED: BookingDetail = {
  id: 501,
  code: 'BK-20261220-001',
  status: 'CONFIRMED',
  customerId: 10,
  customerName: 'Nguyễn Văn An',
  serviceId: 10,
  serviceName: 'Tắm Spa Thư Giãn',
  serviceType: 'SPA',
  petId: 21,
  petName: 'Mochi',
  groomerId: 31,
  groomerName: 'Minh Anh',
  startTime: '2026-12-20T02:00:00Z',
  endTime: '2026-12-20T03:00:00Z',
  totalAmount: 300000,
  depositAmount: 90000,
  paidAmount: 90000,
  remainingAmount: 210000,
  holdExpiresAt: null,
  note: null,
  canCancel: true,
  canReschedule: true,
  payments: [
    {
      id: 901,
      paymentType: 'BOOKING_DEPOSIT',
      provider: 'PAYOS',
      txnRef: 'BK-20261220-001-DEP',
      amount: 90000,
      status: 'SUCCESS',
      paidAt: '2026-12-19T10:05:00Z',
      createdAt: '2026-12-19T10:00:00Z',
    },
  ],
  createdAt: '2026-12-19T10:00:00Z',
  updatedAt: '2026-12-19T10:05:00Z',
}

const DETAIL_REFUND_PENDING: BookingDetail = {
  ...DETAIL_CONFIRMED,
  id: 502,
  code: 'BK-20261220-REF',
  status: 'CANCELLED',
  canCancel: false,
  canReschedule: false,
  payments: [
    {
      id: 902,
      paymentType: 'BOOKING_DEPOSIT',
      provider: 'PAYOS',
      txnRef: 'BK-20261220-REF-DEP',
      amount: 90000,
      status: 'REFUND_PENDING',
      paidAt: '2026-12-19T11:05:00Z',
      createdAt: '2026-12-19T11:00:00Z',
    },
  ],
}

function setRole(role: 'ADMIN' | 'SALES') {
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

function renderAdminBookingsPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminBookingsPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminBookingsPage', () => {
  beforeEach(() => {
    wsHandlers.clear()
  })

  afterEach(() => {
    cleanup()
    wsHandlers.clear()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('allows SALES to check-in/no-show and collect 70% balance without fetching groomers or seeing assign/refund', async () => {
    setRole('SALES')
    vi.spyOn(bookingApi, 'listAdminBookings').mockResolvedValue({
      items: SAMPLE_ADMIN_BOOKINGS,
      meta: { page: 0, size: 20, total: 2 },
    })
    const groomersSpy = vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue(SAMPLE_GROOMERS)
    vi.spyOn(bookingApi, 'getAdminBooking').mockImplementation(async (code) =>
      code === 'BK-20261220-001' ? DETAIL_CONFIRMED : DETAIL_REFUND_PENDING,
    )
    const statusSpy = vi
      .spyOn(bookingApi, 'updateAdminBookingStatus')
      .mockResolvedValueOnce({ ...DETAIL_CONFIRMED, status: 'CHECKED_IN' })
    const balanceSpy = vi
      .spyOn(paymentApi, 'recordBookingBalancePayment')
      .mockResolvedValueOnce({
        payment: {
          id: 905,
          orderId: null,
          orderCode: null,
          bookingId: 501,
          bookingCode: 'BK-20261220-001',
          paymentType: 'BOOKING_BALANCE',
          provider: 'PAYOS',
          txnRef: 'BK-20261220-001-BAL',
          amount: 210000,
          status: 'PENDING',
          paidAt: null,
          createdAt: '2026-12-20T02:30:00Z',
        },
        paymentUrl: 'https://pay.payos.vn/web/balance-70',
        qrCode: '000201010212...',
      })

    renderAdminBookingsPage()
    expect(await screen.findByText('BK-20261220-001')).toBeTruthy()
    expect(groomersSpy).not.toHaveBeenCalled()

    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })
    fireEvent.click(detailBtns[0])

    expect(await screen.findByText('Nguyễn Văn An')).toBeTruthy()
    expect(screen.queryByRole('button', { name: /Đổi Groomer/i })).toBeNull()
    expect(screen.getByRole('button', { name: /Check-in/i })).toBeTruthy()
    expect(screen.getByRole('button', { name: /No-show/i })).toBeTruthy()

    // Collect 70% via PayOS link
    fireEvent.click(screen.getByRole('button', { name: /Thu nốt 70% \(PayOS\)/i }))
    await waitFor(() => {
      expect(balanceSpy).toHaveBeenCalledWith('BK-20261220-001', 'PAYOS')
    })
    const payosLink = await screen.findByRole('link', { name: /Mở cổng PayOS/i })
    expect(payosLink.getAttribute('href')).toBe('https://pay.payos.vn/web/balance-70')

    // Check-in
    fireEvent.click(screen.getByRole('button', { name: /Check-in/i }))
    await waitFor(() => {
      expect(statusSpy).toHaveBeenCalledWith('BK-20261220-001', 'CHECKED_IN')
    })

    // Refund button MUST NOT appear for SALES
    fireEvent.click(detailBtns[1])
    await screen.findByText('BK-20261220-REF-DEP')
    expect(screen.queryByRole('button', { name: /Xác nhận đã hoàn tiền/i })).toBeNull()
  })

  it('allows ADMIN to fetch groomers, assign groomer, and confirm manual refund', async () => {
    setRole('ADMIN')
    vi.spyOn(bookingApi, 'listAdminBookings').mockResolvedValue({
      items: SAMPLE_ADMIN_BOOKINGS,
      meta: { page: 0, size: 20, total: 2 },
    })
    const groomersSpy = vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue(SAMPLE_GROOMERS)
    vi.spyOn(bookingApi, 'getAdminBooking').mockImplementation(async (code) =>
      code === 'BK-20261220-001' ? DETAIL_CONFIRMED : DETAIL_REFUND_PENDING,
    )
    const assignSpy = vi.spyOn(bookingApi, 'assignGroomer').mockResolvedValueOnce({
      ...DETAIL_CONFIRMED,
      groomerId: 32,
      groomerName: 'Quốc Bảo',
    })
    const refundSpy = vi.spyOn(paymentApi, 'confirmManualRefund').mockResolvedValueOnce({
      id: 902,
      orderId: null,
      orderCode: null,
      bookingId: 502,
      bookingCode: 'BK-20261220-REF',
      paymentType: 'BOOKING_DEPOSIT',
      provider: 'PAYOS',
      txnRef: 'BK-20261220-REF-DEP',
      amount: 90000,
      status: 'REFUNDED',
      paidAt: '2026-12-19T11:05:00Z',
      createdAt: '2026-12-19T11:00:00Z',
    })

    renderAdminBookingsPage()
    await waitFor(() => {
      expect(groomersSpy).toHaveBeenCalledTimes(1)
    })

    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })
    fireEvent.click(detailBtns[0])

    const groomerSelect = await screen.findByLabelText(/Phân công Groomer/i)
    fireEvent.change(groomerSelect, { target: { value: '32' } })
    fireEvent.click(screen.getByRole('button', { name: /Đổi Groomer/i }))

    await waitFor(() => {
      expect(assignSpy).toHaveBeenCalledWith('BK-20261220-001', 32)
    })

    fireEvent.click(detailBtns[1])
    const refundBtn = await screen.findByRole('button', { name: /Xác nhận đã hoàn tiền/i })
    fireEvent.click(refundBtn)

    await waitFor(() => {
      expect(refundSpy).toHaveBeenCalledWith(902)
    })
  })

  it('renders SpaProgressTimeline in detail panel and refreshes schedule on /topic/staff/schedule events', async () => {
    setRole('ADMIN')
    const listSpy = vi.spyOn(bookingApi, 'listAdminBookings').mockResolvedValue({
      items: SAMPLE_ADMIN_BOOKINGS,
      meta: { page: 0, size: 20, total: 2 },
    })
    vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue(SAMPLE_GROOMERS)
    const detailSpy = vi.spyOn(bookingApi, 'getAdminBooking').mockResolvedValue({
      ...DETAIL_CONFIRMED,
      status: 'IN_PROGRESS',
      progressSteps: [
        {
          id: 1,
          bookingCode: 'BK-20261220-001',
          step: 'CHECKED_IN',
          note: 'Đã đón bé ở quầy',
          mediaUrl: null,
          updatedById: 3,
          updatedByName: 'Nhân viên Sales',
          createdAt: '2026-12-20T02:00:00Z',
        },
        {
          id: 2,
          bookingCode: 'BK-20261220-001',
          step: 'BATHING',
          note: 'Đang tắm bọt',
          mediaUrl: 'https://res.cloudinary.com/mochipet/image/upload/v1/progress/admin-bath.jpg',
          updatedById: 31,
          updatedByName: 'Minh Anh',
          createdAt: '2026-12-20T02:10:00Z',
        },
      ],
    })

    renderAdminBookingsPage()
    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })
    fireEvent.click(detailBtns[0])

    expect(await screen.findByText('Đã đón bé ở quầy')).toBeTruthy()
    expect(screen.getByText('Đang tắm bọt')).toBeTruthy()
    const img = screen.getByAltText(/Ảnh tiến trình Tắm & Vệ sinh/i) as HTMLImageElement
    expect(img.src).toBe(
      'https://res.cloudinary.com/mochipet/image/upload/f_auto,q_auto,w_480,c_limit/v1/progress/admin-bath.jpg',
    )

    expect(wsHandlers.has('/topic/staff/schedule')).toBe(true)
    expect(listSpy).toHaveBeenCalledTimes(1)
    expect(detailSpy).toHaveBeenCalledTimes(1)

    act(() => {
      emitWs('/topic/staff/schedule', {
        bookingCode: 'BK-20261220-001',
        groomerId: 31,
        status: 'IN_PROGRESS',
        action: 'PROGRESS_UPDATED',
        occurredAt: '2026-12-20T02:15:00Z',
      })
    })

    await waitFor(() => {
      expect(listSpy).toHaveBeenCalledTimes(2)
      expect(detailSpy).toHaveBeenCalledTimes(2)
    })
  })

  it('displays VietQR refund box when booking REFUND_PENDING payment has bank info and warns when missing', async () => {
    setRole('ADMIN')
    vi.spyOn(bookingApi, 'listAdminBookings').mockResolvedValue({
      items: SAMPLE_ADMIN_BOOKINGS,
      meta: { page: 0, size: 20, total: 2 },
    })
    vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue(SAMPLE_GROOMERS)
    vi.spyOn(bookingApi, 'getAdminBooking')
      .mockResolvedValueOnce({
        ...DETAIL_REFUND_PENDING,
        code: 'BK-20261220-001',
        payments: [
          {
            ...DETAIL_REFUND_PENDING.payments[0],
            refundBankInfo: {
              bankCode: '970422',
              bankName: 'MB Bank',
              accountNumber: '8888999900',
              accountName: 'TRAN BINH',
              submittedAt: '2026-12-23T05:00:00Z',
            },
          },
        ],
      })
      .mockResolvedValueOnce({
        ...DETAIL_REFUND_PENDING,
        payments: [
          {
            ...DETAIL_REFUND_PENDING.payments[0],
            refundBankInfo: null,
          },
        ],
      })

    renderAdminBookingsPage()
    const detailBtns = await screen.findAllByRole('button', { name: /Chi tiết/i })

    // Case 1: with refundBankInfo
    fireEvent.click(detailBtns[0])
    const qrImg = (await screen.findByAltText(/Mã VietQR hoàn tiền/i)) as HTMLImageElement
    expect(qrImg.src).toContain('https://img.vietqr.io/image/970422-8888999900-compact2.png')
    expect(qrImg.src).toContain('amount=90000')
    expect(screen.getByText(/HOAN TIEN BK-20261220-001/)).toBeTruthy()

    // Case 2: missing refundBankInfo
    fireEvent.click(detailBtns[1])
    const warning = await screen.findByRole('alert')
    expect(warning.textContent).toMatch(/chưa cung cấp thông tin tài khoản ngân hàng/i)
    expect(screen.queryByAltText(/Mã VietQR hoàn tiền/i)).toBeNull()
  })

  it('highlights bookings with refundPending in soft-red and displays Cần hoàn tiền cọc badge', async () => {
    setRole('ADMIN')
    vi.spyOn(bookingApi, 'listAdminBookings').mockResolvedValue({
      items: [
        { ...SAMPLE_ADMIN_BOOKINGS[0], refundPending: false },
        { ...SAMPLE_ADMIN_BOOKINGS[1], refundPending: true },
      ],
      meta: { page: 0, size: 20, total: 2 },
    })
    vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue(SAMPLE_GROOMERS)

    renderAdminBookingsPage()

    expect(await screen.findByText('BK-20261220-REF')).toBeTruthy()
    expect(screen.getByText('Cần hoàn tiền cọc')).toBeTruthy()
    expect(screen.getByText(/1 lịch hẹn cần hoàn tiền cọc/i)).toBeTruthy()

    const normalArticle = screen.getByText('BK-20261220-001').closest('article')
    const refundArticle = screen.getByText('BK-20261220-REF').closest('article')
    expect(normalArticle?.className).toContain('bg-white')
    expect(refundArticle?.className).toContain('bg-[#FEF2F2]')
  })
})
