import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { browserNavigation } from '../../lib/api'
import { bookingApi } from '../../lib/bookingApi'
import { paymentApi } from '../../lib/paymentApi'
import type { AvailabilityResponse, BookingDetail, BookingProgress } from '../../types/booking'
import { BookingDetailPage } from './BookingDetailPage'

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

const SAMPLE_BOOKING_PENDING: BookingDetail = {
  id: 501,
  code: 'BK-20261220-001',
  status: 'PENDING_DEPOSIT',
  customerId: 10,
  customerName: 'Nguyễn Văn An',
  serviceId: 10,
  serviceName: 'Tắm Spa Thư Giãn',
  serviceType: 'SPA',
  petId: 21,
  petName: 'Mochi',
  groomerId: 31,
  groomerName: 'Minh Anh',
  startTime: '2026-12-22T02:00:00Z',
  endTime: '2026-12-22T03:00:00Z',
  totalAmount: 300000,
  depositAmount: 90000,
  paidAmount: 0,
  remainingAmount: 300000,
  holdExpiresAt: '2026-12-20T14:00:00Z',
  note: 'Nhẹ tay vùng tai',
  canCancel: true,
  canReschedule: true,
  payments: [
    {
      id: 901,
      paymentType: 'BOOKING_DEPOSIT',
      provider: 'PAYOS',
      txnRef: 'BK-20261220-001-1',
      amount: 90000,
      status: 'PENDING',
      paidAt: null,
      createdAt: '2026-12-20T13:45:00Z',
    },
  ],
  createdAt: '2026-12-20T13:45:00Z',
  updatedAt: '2026-12-20T13:45:00Z',
}

const SAMPLE_BOOKING_CONFIRMED: BookingDetail = {
  ...SAMPLE_BOOKING_PENDING,
  status: 'CONFIRMED',
  paidAmount: 90000,
  remainingAmount: 210000,
  holdExpiresAt: null,
  payments: [
    {
      id: 901,
      paymentType: 'BOOKING_DEPOSIT',
      provider: 'PAYOS',
      txnRef: 'BK-20261220-001-1',
      amount: 90000,
      status: 'SUCCESS',
      paidAt: '2026-12-20T13:48:00Z',
      createdAt: '2026-12-20T13:45:00Z',
    },
  ],
}

const FUTURE_RESCHEDULE_DATE = new Date(Date.now() + 2 * 86_400_000).toISOString().slice(0, 10)

const SAMPLE_AVAILABILITY: AvailabilityResponse = {
  date: FUTURE_RESCHEDULE_DATE,
  serviceId: 10,
  durationMinutes: 60,
  slots: [
    {
      startTime: `${FUTURE_RESCHEDULE_DATE}T07:00:00Z`,
      endTime: `${FUTURE_RESCHEDULE_DATE}T08:00:00Z`,
      label: '14:00 - 15:00',
      availableGroomers: [
        { id: 32, fullName: 'Quốc Bảo', email: 'quocbao@petcare.local' },
      ],
    },
  ],
}

function renderBookingDetail(code = 'BK-20261220-001') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[`/bookings/${code}`]}>
        <Routes>
          <Route path="/bookings/:code" element={<BookingDetailPage />} />
          <Route path="/bookings" element={<div>Danh sách lịch Spa</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('BookingDetailPage', () => {
  beforeEach(() => {
    wsHandlers.clear()
  })

  afterEach(() => {
    cleanup()
    wsHandlers.clear()
    vi.restoreAllMocks()
  })

  it('retries PayOS 30% deposit when status is PENDING_DEPOSIT', async () => {
    vi.spyOn(bookingApi, 'getCustomerBooking').mockResolvedValueOnce(SAMPLE_BOOKING_PENDING)
    const payosSpy = vi.spyOn(paymentApi, 'createPayosPayment').mockResolvedValueOnce({
      checkoutUrl: 'https://pay.payos.vn/web/deposit-retry',
      qrCode: '000201010212...',
      paymentLinkId: 'link-dep-retry',
      txnRef: '1734760000901',
      payosOrderCode: 1734760000901,
      amount: 90000,
      orderCode: null,
      bookingCode: 'BK-20261220-001',
    })
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    renderBookingDetail()

    const payBtn = await screen.findByRole('button', { name: /Thanh toán cọc PayOS \(30%\)/i })
    expect(screen.getByText(/^Đặt cọc 30%/)).toBeTruthy()
    fireEvent.click(payBtn)

    await waitFor(() => {
      expect(payosSpy).toHaveBeenCalledWith({ bookingCode: 'BK-20261220-001' })
      expect(assignSpy).toHaveBeenCalledWith('https://pay.payos.vn/web/deposit-retry')
    })
  })

  it('reschedules booking via availability slots and handles 409 SLOT_TAKEN', async () => {
    vi.spyOn(bookingApi, 'getCustomerBooking').mockResolvedValueOnce(SAMPLE_BOOKING_CONFIRMED)
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue(SAMPLE_AVAILABILITY)

    const config = {} as InternalAxiosRequestConfig
    const response: AxiosResponse = {
      status: 409,
      statusText: 'Conflict',
      headers: {},
      config,
      data: {
        success: false,
        error: { code: 'SLOT_TAKEN', message: 'Selected time slot is no longer available' },
      },
    }
    const rescheduleSpy = vi
      .spyOn(bookingApi, 'rescheduleCustomerBooking')
      .mockRejectedValueOnce(new AxiosError('Conflict', '409', config, null, response))
      .mockResolvedValueOnce({
        ...SAMPLE_BOOKING_CONFIRMED,
        groomerId: 32,
        groomerName: 'Quốc Bảo',
        startTime: `${FUTURE_RESCHEDULE_DATE}T07:00:00Z`,
        endTime: `${FUTURE_RESCHEDULE_DATE}T08:00:00Z`,
      })

    renderBookingDetail()

    const toggleBtn = await screen.findByRole('button', { name: /Đổi lịch/i })
    fireEvent.click(toggleBtn)

    const dateInput = screen.getByLabelText(/Ngày hẹn mới/i)
    fireEvent.change(dateInput, { target: { value: FUTURE_RESCHEDULE_DATE } })

    const slotBtn = await screen.findByRole('button', { name: /14:00 - 15:00/i })
    fireEvent.click(slotBtn)

    fireEvent.click(screen.getByRole('button', { name: /Xác nhận đổi lịch/i }))
    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toMatch(/vừa có người đặt/i)

    // Retry succeeding reschedule
    const slotBtnRetry = await screen.findByRole('button', { name: /14:00 - 15:00/i })
    fireEvent.click(slotBtnRetry)
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận đổi lịch/i }))

    await waitFor(() => {
      expect(rescheduleSpy).toHaveBeenLastCalledWith('BK-20261220-001', {
        startTime: `${FUTURE_RESCHEDULE_DATE}T07:00:00Z`,
        groomerId: undefined,
      })
    })
    expect(await screen.findByText(/Quốc Bảo/)).toBeTruthy()
  })

  it('shows 24h refund policy note and cancels booking', async () => {
    vi.spyOn(bookingApi, 'getCustomerBooking').mockResolvedValueOnce(SAMPLE_BOOKING_CONFIRMED)
    const cancelSpy = vi.spyOn(bookingApi, 'cancelCustomerBooking').mockResolvedValueOnce({
      ...SAMPLE_BOOKING_CONFIRMED,
      status: 'CANCELLED',
      canCancel: false,
      canReschedule: false,
    })

    renderBookingDetail()

    const note = await screen.findByRole('note')
    expect(note.textContent).toMatch(/24 giờ/i)
    expect(screen.queryByRole('button', { name: /Thanh toán cọc PayOS/i })).toBeNull()

    fireEvent.click(screen.getByRole('button', { name: /Hủy lịch/i }))
    await waitFor(() => {
      expect(cancelSpy).toHaveBeenCalledWith('BK-20261220-001')
    })
    expect(await screen.findByText('Đã hủy')).toBeTruthy()
  })

  it('renders initial progressSteps and appends live WebSocket BookingProgress frame without page reload', async () => {
    const initialStep: BookingProgress = {
      id: 1,
      bookingCode: 'BK-20261220-001',
      step: 'CHECKED_IN',
      note: 'Bé đã check-in tại quầy',
      mediaUrl: null,
      updatedById: 2,
      updatedByName: 'Lễ tân Hoa',
      createdAt: '2026-12-22T02:00:00Z',
    }
    const incomingStep: BookingProgress = {
      id: 2,
      bookingCode: 'BK-20261220-001',
      step: 'BATHING',
      note: 'Đang tắm thảo dược dịu nhẹ',
      mediaUrl: 'https://res.cloudinary.com/mochipet/image/upload/v1/progress/bathing.jpg',
      updatedById: 31,
      updatedByName: 'Minh Anh',
      createdAt: '2026-12-22T02:15:00Z',
    }

    const getBookingSpy = vi
      .spyOn(bookingApi, 'getCustomerBooking')
      .mockResolvedValueOnce({
        ...SAMPLE_BOOKING_CONFIRMED,
        status: 'IN_PROGRESS',
        canCancel: false,
        canReschedule: false,
        progressSteps: [initialStep],
      })
      .mockResolvedValueOnce({
        ...SAMPLE_BOOKING_CONFIRMED,
        status: 'IN_PROGRESS',
        canCancel: false,
        canReschedule: false,
        progressSteps: [initialStep, incomingStep],
      })

    renderBookingDetail()

    expect(await screen.findByText('Bé đã check-in tại quầy')).toBeTruthy()
    expect(screen.getByText(/Lễ tân Hoa/)).toBeTruthy()
    expect(wsHandlers.has('/user/queue/bookings/BK-20261220-001')).toBe(true)

    act(() => {
      emitWs('/user/queue/bookings/BK-20261220-001', incomingStep)
    })

    expect(await screen.findByText('Đang tắm thảo dược dịu nhẹ')).toBeTruthy()
    const img = screen.getByAltText(/Ảnh tiến trình Tắm & Vệ sinh/i) as HTMLImageElement
    expect(img.src).toBe(
      'https://res.cloudinary.com/mochipet/image/upload/f_auto,q_auto,w_480,c_limit/v1/progress/bathing.jpg',
    )
    await waitFor(() => {
      expect(getBookingSpy).toHaveBeenCalledTimes(2)
    })
  })

  it('opens refund bank form when cancelling eligible >24h CONFIRMED booking and submits bank info', async () => {
    const futureStart = new Date(Date.now() + 48 * 60 * 60 * 1000).toISOString()
    const futureEnd = new Date(Date.now() + 49 * 60 * 60 * 1000).toISOString()
    const eligibleBooking: BookingDetail = {
      ...SAMPLE_BOOKING_CONFIRMED,
      startTime: futureStart,
      endTime: futureEnd,
    }

    vi.spyOn(bookingApi, 'getCustomerBooking').mockResolvedValueOnce(eligibleBooking)
    const cancelSpy = vi.spyOn(bookingApi, 'cancelCustomerBooking').mockResolvedValueOnce({
      ...eligibleBooking,
      status: 'CANCELLED',
      canCancel: false,
      canReschedule: false,
      payments: [
        {
          ...eligibleBooking.payments[0],
          status: 'REFUND_PENDING',
          refundBankInfo: {
            bankCode: '970436',
            bankName: 'Vietcombank',
            accountNumber: '0123456789',
            accountName: 'NGUYEN VAN AN',
            submittedAt: '2026-12-23T05:00:00Z',
          },
        },
      ],
    })

    renderBookingDetail()

    const cancelBtn = await screen.findByRole('button', { name: /Hủy lịch/i })
    fireEvent.click(cancelBtn)

    expect(cancelSpy).not.toHaveBeenCalled()
    fireEvent.change(await screen.findByLabelText(/Ngân hàng nhận hoàn tiền/i), {
      target: { value: '970436' },
    })
    fireEvent.change(screen.getByLabelText(/Số tài khoản/i), {
      target: { value: '0123456789' },
    })
    fireEvent.change(screen.getByLabelText(/Tên chủ tài khoản/i), {
      target: { value: 'NGUYEN VAN AN' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận hủy & gửi STK/i }))

    await waitFor(() => {
      expect(cancelSpy).toHaveBeenCalledWith('BK-20261220-001', {
        bankCode: '970436',
        bankName: 'Vietcombank',
        accountNumber: '0123456789',
        accountName: 'NGUYEN VAN AN',
      })
    })
    expect(await screen.findByText('0123456789')).toBeTruthy()
  })

  it('allows submitting or updating REFUND_PENDING bank info on BookingDetailPage', async () => {
    const refundPendingBooking: BookingDetail = {
      ...SAMPLE_BOOKING_CONFIRMED,
      status: 'CANCELLED',
      canCancel: false,
      canReschedule: false,
      payments: [
        {
          ...SAMPLE_BOOKING_CONFIRMED.payments[0],
          status: 'REFUND_PENDING',
          refundBankInfo: null,
        },
      ],
    }

    const getBookingSpy = vi
      .spyOn(bookingApi, 'getCustomerBooking')
      .mockResolvedValueOnce(refundPendingBooking)
      .mockResolvedValueOnce({
        ...refundPendingBooking,
        payments: [
          {
            ...refundPendingBooking.payments[0],
            refundBankInfo: {
              bankCode: '970416',
              bankName: 'ACB',
              accountNumber: '55556666',
              accountName: 'NGUYEN VAN AN',
              submittedAt: '2026-12-23T05:10:00Z',
            },
          },
        ],
      })

    const submitSpy = vi.spyOn(paymentApi, 'submitRefundBankInfo').mockResolvedValueOnce({
      id: 901,
      orderId: null,
      orderCode: null,
      bookingId: 501,
      bookingCode: 'BK-20261220-001',
      paymentType: 'BOOKING_DEPOSIT',
      provider: 'PAYOS',
      txnRef: 'BK-20261220-001-1',
      amount: 90000,
      status: 'REFUND_PENDING',
      paidAt: '2026-12-20T13:48:00Z',
      createdAt: '2026-12-20T13:45:00Z',
      refundBankInfo: {
        bankCode: '970416',
        bankName: 'ACB',
        accountNumber: '55556666',
        accountName: 'NGUYEN VAN AN',
        submittedAt: '2026-12-23T05:10:00Z',
      },
    })

    renderBookingDetail()

    fireEvent.change(await screen.findByLabelText(/Ngân hàng nhận hoàn tiền/i), {
      target: { value: '970416' },
    })
    fireEvent.change(screen.getByLabelText(/Số tài khoản/i), {
      target: { value: '55556666' },
    })
    fireEvent.change(screen.getByLabelText(/Tên chủ tài khoản/i), {
      target: { value: 'NGUYEN VAN AN' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Lưu tài khoản hoàn tiền/i }))

    await waitFor(() => {
      expect(submitSpy).toHaveBeenCalledWith(901, {
        bankCode: '970416',
        bankName: 'ACB',
        accountNumber: '55556666',
        accountName: 'NGUYEN VAN AN',
      })
      expect(getBookingSpy).toHaveBeenCalledTimes(2)
    })
    expect(await screen.findByText('55556666')).toBeTruthy()
  })
})
