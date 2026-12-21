import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { browserNavigation } from '../lib/api'
import { bookingApi } from '../lib/bookingApi'
import { paymentApi } from '../lib/paymentApi'
import type { AvailabilityResponse, BookingDetail, BookingProgress } from '../types/booking'
import { BookingDetailPage } from './BookingDetailPage'

const wsHandlers = vi.hoisted(() => new Map<string, Set<(data: unknown) => void>>())

vi.mock('../contexts/WebSocketContext', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../contexts/WebSocketContext')>()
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

const SAMPLE_AVAILABILITY: AvailabilityResponse = {
  date: '2026-12-23',
  serviceId: 10,
  durationMinutes: 60,
  slots: [
    {
      startTime: '2026-12-23T07:00:00Z',
      endTime: '2026-12-23T08:00:00Z',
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
        startTime: '2026-12-23T07:00:00Z',
        endTime: '2026-12-23T08:00:00Z',
      })

    renderBookingDetail()

    const toggleBtn = await screen.findByRole('button', { name: /Đổi lịch/i })
    fireEvent.click(toggleBtn)

    const dateInput = screen.getByLabelText(/Ngày hẹn mới/i)
    fireEvent.change(dateInput, { target: { value: '2026-12-23' } })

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
        startTime: '2026-12-23T07:00:00Z',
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
    expect(img.src).toBe('https://res.cloudinary.com/mochipet/image/upload/v1/progress/bathing.jpg')
    await waitFor(() => {
      expect(getBookingSpy).toHaveBeenCalledTimes(2)
    })
  })
})
