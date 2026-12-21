import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { bookingApi } from '../lib/bookingApi'
import { paymentApi } from '../lib/paymentApi'
import { petApi } from '../lib/petApi'
import { uploadApi } from '../lib/uploadApi'
import { useAuthStore } from '../stores/authStore'
import type { BookingDetail, BookingSummary } from '../types/booking'
import type { PetResponse } from '../types/pet'
import { StaffBookingsPage } from './StaffBookingsPage'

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

const BOOKING_CHECKED_IN: BookingSummary = {
  id: 601,
  code: 'BK-20261220-STF1',
  status: 'CHECKED_IN',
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
}

const BOOKING_IN_PROGRESS_UNPAID: BookingSummary = {
  ...BOOKING_CHECKED_IN,
  id: 602,
  code: 'BK-20261220-STF2',
  status: 'IN_PROGRESS',
  paidAmount: 90000,
}

const BOOKING_IN_PROGRESS_PAID: BookingSummary = {
  ...BOOKING_IN_PROGRESS_UNPAID,
  paidAmount: 300000,
}

const SAMPLE_PET: PetResponse = {
  id: 21,
  ownerId: 10,
  name: 'Mochi',
  species: 'DOG',
  breed: 'Poodle',
  gender: 'FEMALE',
  birthDate: '2023-05-01',
  weightKg: 6.5,
  coatType: 'CURLY',
  allergenTags: ['CHICKEN'],
  allergies: 'Nhạy cảm với dầu gội hương nồng',
  healthNotes: 'Hơi sợ tiếng máy sấy',
  avatarUrl: null,
  createdAt: '2026-12-01T08:00:00Z',
}

const DETAIL_BASE: BookingDetail = {
  id: 601,
  code: 'BK-20261220-STF1',
  status: 'IN_PROGRESS',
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
  canCancel: false,
  canReschedule: false,
  payments: [],
  createdAt: '2026-12-19T10:00:00Z',
  updatedAt: '2026-12-20T02:00:00Z',
}

function setGroomerAuth() {
  useAuthStore.getState().setAuth({
    accessToken: 'jwt-groomer',
    refreshToken: 'rt-groomer',
    expiresInSeconds: 900,
    user: {
      id: 31,
      email: 'minhanh@petcare.local',
      fullName: 'Minh Anh',
      phone: '0903334455',
      avatarUrl: null,
      role: 'GROOMER',
      status: 'ACTIVE',
    },
  })
}

function renderStaffBookingsPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <StaffBookingsPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('StaffBookingsPage', () => {
  beforeEach(() => {
    wsHandlers.clear()
  })

  afterEach(() => {
    cleanup()
    wsHandlers.clear()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('starts a CHECKED_IN booking and loads pet summary panel', async () => {
    setGroomerAuth()
    vi.spyOn(bookingApi, 'listStaffTodayBookings').mockResolvedValue([BOOKING_CHECKED_IN])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    const getPetSpy = vi.spyOn(petApi, 'getPet').mockResolvedValue(SAMPLE_PET)
    const startSpy = vi
      .spyOn(bookingApi, 'startStaffBooking')
      .mockResolvedValue({ ...DETAIL_BASE, status: 'IN_PROGRESS' })

    renderStaffBookingsPage()

    expect(await screen.findByText('BK-20261220-STF1')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Hồ sơ thú cưng/i }))
    await waitFor(() => {
      expect(getPetSpy).toHaveBeenCalledWith(21)
    })
    expect(await screen.findByText(/Hơi sợ tiếng máy sấy/i)).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: /Bắt đầu thực hiện/i }))
    await waitFor(() => {
      expect(startSpy).toHaveBeenCalledWith('BK-20261220-STF1')
    })
  })

  it('disables complete until remaining 70% balance is paid, then completes after payment', async () => {
    setGroomerAuth()
    const todaySpy = vi
      .spyOn(bookingApi, 'listStaffTodayBookings')
      .mockResolvedValueOnce([BOOKING_IN_PROGRESS_UNPAID])
      .mockResolvedValue([BOOKING_IN_PROGRESS_PAID])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    const balanceSpy = vi
      .spyOn(paymentApi, 'recordBookingBalancePayment')
      .mockResolvedValueOnce({
        payment: {
          id: 950,
          orderId: null,
          orderCode: null,
          bookingId: 602,
          bookingCode: 'BK-20261220-STF2',
          paymentType: 'BOOKING_BALANCE',
          provider: 'CASH',
          txnRef: 'BK-20261220-STF2-BAL',
          amount: 210000,
          status: 'SUCCESS',
          paidAt: '2026-12-20T02:55:00Z',
          createdAt: '2026-12-20T02:55:00Z',
        },
        paymentUrl: null,
      })
    const completeSpy = vi
      .spyOn(bookingApi, 'completeStaffBooking')
      .mockResolvedValueOnce({
        ...DETAIL_BASE,
        id: 602,
        code: 'BK-20261220-STF2',
        status: 'COMPLETED',
        paidAmount: 300000,
        remainingAmount: 0,
      })

    renderStaffBookingsPage()

    const completeBtn = (await screen.findByRole('button', {
      name: /Hoàn thành dịch vụ/i,
    })) as HTMLButtonElement
    expect(completeBtn.disabled).toBe(true)
    expect(screen.getByText(/Cần thu đủ 70% số tiền còn lại/i)).toBeTruthy()

    // Collect 70% cash
    fireEvent.click(screen.getByRole('button', { name: /Thu nốt 70% \(Tiền mặt\)/i }))
    await waitFor(() => {
      expect(balanceSpy).toHaveBeenCalledWith('BK-20261220-STF2', 'CASH')
      expect(todaySpy).toHaveBeenCalledTimes(2)
    })

    await waitFor(() => {
      const refreshedBtn = screen.getByRole('button', {
        name: /Hoàn thành dịch vụ/i,
      }) as HTMLButtonElement
      expect(refreshedBtn.disabled).toBe(false)
    })

    fireEvent.click(screen.getByRole('button', { name: /Hoàn thành dịch vụ/i }))
    await waitFor(() => {
      expect(completeSpy).toHaveBeenCalledWith('BK-20261220-STF2')
    })
  })

  it('uploads progress photo to Cloudinary folder "progress" and submits BATHING progress step', async () => {
    setGroomerAuth()
    vi.spyOn(bookingApi, 'listStaffTodayBookings').mockResolvedValue([BOOKING_IN_PROGRESS_UNPAID])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    const uploadSpy = vi
      .spyOn(uploadApi, 'uploadImage')
      .mockResolvedValueOnce('https://res.cloudinary.com/mochipet/image/upload/v1/progress/bath1.jpg')
    const progressSpy = vi
      .spyOn(bookingApi, 'addStaffBookingProgress')
      .mockResolvedValueOnce({
        id: 101,
        bookingCode: 'BK-20261220-STF2',
        step: 'BATHING',
        note: 'Bé hợp tác tốt khi tắm',
        mediaUrl: 'https://res.cloudinary.com/mochipet/image/upload/v1/progress/bath1.jpg',
        updatedById: 31,
        updatedByName: 'Minh Anh',
        createdAt: '2026-12-20T02:10:00Z',
      })

    renderStaffBookingsPage()

    const progressToggle = await screen.findByRole('button', { name: /Tiến trình Spa/i })
    fireEvent.click(progressToggle)

    const fileInput = await screen.findByLabelText(/Tải ảnh tiến trình Spa/i)
    const file = new File(['mock-image'], 'bath.png', { type: 'image/png' })
    fireEvent.change(fileInput, { target: { files: [file] } })

    await waitFor(() => {
      expect(uploadSpy).toHaveBeenCalledWith(file, 'progress')
    })
    expect(await screen.findByAltText(/Xem trước ảnh tiến trình/i)).toBeTruthy()

    const stepSelect = screen.getByLabelText(/Bước tiến trình Spa/i)
    fireEvent.change(stepSelect, { target: { value: 'BATHING' } })

    const noteInput = screen.getByLabelText(/Ghi chú tiến trình/i)
    fireEvent.change(noteInput, { target: { value: 'Bé hợp tác tốt khi tắm' } })

    fireEvent.click(screen.getByRole('button', { name: /Cập nhật tiến trình/i }))

    await waitFor(() => {
      expect(progressSpy).toHaveBeenCalledWith('BK-20261220-STF2', {
        step: 'BATHING',
        note: 'Bé hợp tác tốt khi tắm',
        mediaUrl: 'https://res.cloudinary.com/mochipet/image/upload/v1/progress/bath1.jpg',
      })
    })

    expect(await screen.findByText('Bé hợp tác tốt khi tắm')).toBeTruthy()
  })

  it('refreshes staff schedule queries when /topic/staff/schedule emits an event', async () => {
    setGroomerAuth()
    const todaySpy = vi
      .spyOn(bookingApi, 'listStaffTodayBookings')
      .mockResolvedValue([BOOKING_CHECKED_IN])
    const listSpy = vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [BOOKING_CHECKED_IN],
      meta: { page: 0, size: 20, total: 1 },
    })

    renderStaffBookingsPage()

    await waitFor(() => {
      expect(todaySpy).toHaveBeenCalledTimes(1)
      expect(listSpy).toHaveBeenCalledTimes(1)
    })
    expect(wsHandlers.has('/topic/staff/schedule')).toBe(true)

    act(() => {
      emitWs('/topic/staff/schedule', {
        bookingCode: 'BK-20261220-STF1',
        groomerId: 31,
        status: 'CHECKED_IN',
        action: 'CHECKED_IN',
        occurredAt: '2026-12-20T02:00:00Z',
      })
    })

    await waitFor(() => {
      expect(todaySpy).toHaveBeenCalledTimes(2)
      expect(listSpy).toHaveBeenCalledTimes(2)
    })
  })

  it('shows Vietnamese error when progress photo upload fails and limits CHECKED_IN booking to CHECKED_IN step', async () => {
    setGroomerAuth()
    vi.spyOn(bookingApi, 'listStaffTodayBookings').mockResolvedValue([BOOKING_CHECKED_IN])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    vi.spyOn(uploadApi, 'uploadImage').mockRejectedValueOnce(
      new Error('Chỉ hỗ trợ ảnh định dạng JPEG, PNG hoặc WebP.'),
    )

    renderStaffBookingsPage()

    fireEvent.click(await screen.findByRole('button', { name: /Tiến trình Spa/i }))

    const stepSelect = (await screen.findByLabelText(/Bước tiến trình Spa/i)) as HTMLSelectElement
    expect(Array.from(stepSelect.options).map((o) => o.value)).toEqual(['CHECKED_IN'])

    const fileInput = screen.getByLabelText(/Tải ảnh tiến trình Spa/i)
    const badFile = new File(['bad'], 'note.txt', { type: 'text/plain' })
    fireEvent.change(fileInput, { target: { files: [badFile] } })

    expect(
      await screen.findByText(/Chỉ hỗ trợ ảnh định dạng JPEG, PNG hoặc WebP\./i),
    ).toBeTruthy()
  })

  it('loads historical progress steps for GROOMER via getStaffBookingProgress and resets draft state on booking change', async () => {
    setGroomerAuth()
    vi.spyOn(bookingApi, 'listStaffTodayBookings').mockResolvedValue([
      BOOKING_CHECKED_IN,
      BOOKING_IN_PROGRESS_UNPAID,
    ])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    const staffProgressSpy = vi
      .spyOn(bookingApi, 'getStaffBookingProgress')
      .mockResolvedValueOnce([
        {
          id: 1,
          bookingCode: 'BK-20261220-STF1',
          step: 'CHECKED_IN',
          note: 'Bé đã check-in tại quầy',
          mediaUrl: null,
          updatedById: 2,
          updatedByName: 'Lễ tân An',
          createdAt: '2026-12-20T01:55:00Z',
        },
        {
          id: 2,
          bookingCode: 'BK-20261220-STF1',
          step: 'BATHING',
          note: 'Đang tắm yến mạch',
          mediaUrl: null,
          updatedById: 31,
          updatedByName: 'Minh Anh',
          createdAt: '2026-12-20T02:05:00Z',
        },
      ])
      .mockResolvedValueOnce([])

    vi.spyOn(uploadApi, 'uploadImage')
      .mockResolvedValueOnce('https://res.cloudinary.com/mochipet/image/upload/v1/progress/draft.jpg')
      .mockRejectedValueOnce(new Error('Lỗi tải ảnh tạm'))

    renderStaffBookingsPage()

    const progressButtons = await screen.findAllByRole('button', { name: /Tiến trình Spa/i })
    fireEvent.click(progressButtons[0])

    await waitFor(() => {
      expect(staffProgressSpy).toHaveBeenCalledWith('BK-20261220-STF1')
    })
    expect(await screen.findByText('Bé đã check-in tại quầy')).toBeTruthy()
    expect(screen.getByText('Đang tắm yến mạch')).toBeTruthy()

    // Enter draft note, upload photo, and trigger upload error on first booking
    const noteInput = screen.getByLabelText(/Ghi chú tiến trình/i) as HTMLTextAreaElement
    fireEvent.change(noteInput, { target: { value: 'Ghi chú nháp của BK1' } })
    expect(noteInput.value).toBe('Ghi chú nháp của BK1')

    const fileInput = screen.getByLabelText(/Tải ảnh tiến trình Spa/i)
    fireEvent.change(fileInput, {
      target: { files: [new File(['img'], 'draft.png', { type: 'image/png' })] },
    })
    expect(await screen.findByAltText(/Xem trước ảnh tiến trình/i)).toBeTruthy()

    fireEvent.change(fileInput, {
      target: { files: [new File(['bad'], 'bad.png', { type: 'image/png' })] },
    })
    expect(await screen.findByText('Lỗi tải ảnh tạm')).toBeTruthy()

    // Switch to second booking -> draft note, photo preview, and upload error must reset
    fireEvent.click(progressButtons[1])
    await waitFor(() => {
      expect(staffProgressSpy).toHaveBeenCalledWith('BK-20261220-STF2')
    })

    const nextNoteInput = (await screen.findByLabelText(
      /Ghi chú tiến trình/i,
    )) as HTMLTextAreaElement
    expect(nextNoteInput.value).toBe('')
    expect(screen.queryByAltText(/Xem trước ảnh tiến trình/i)).toBeNull()
    expect(screen.queryByText('Lỗi tải ảnh tạm')).toBeNull()
  })

  it('invalidates staff and admin booking query keys after collecting 70% balance', async () => {
    setGroomerAuth()
    vi.spyOn(bookingApi, 'listStaffTodayBookings').mockResolvedValue([BOOKING_IN_PROGRESS_UNPAID])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    vi.spyOn(paymentApi, 'recordBookingBalancePayment').mockResolvedValueOnce({
      payment: {
        id: 951,
        orderId: null,
        orderCode: null,
        bookingId: 602,
        bookingCode: 'BK-20261220-STF2',
        paymentType: 'BOOKING_BALANCE',
        provider: 'CASH',
        txnRef: 'BK-20261220-STF2-BAL2',
        amount: 210000,
        status: 'SUCCESS',
        paidAt: '2026-12-20T02:55:00Z',
        createdAt: '2026-12-20T02:55:00Z',
      },
      paymentUrl: null,
    })

    const client = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    })
    const invalidateSpy = vi.spyOn(client, 'invalidateQueries')

    render(
      <QueryClientProvider client={client}>
        <MemoryRouter>
          <StaffBookingsPage />
        </MemoryRouter>
      </QueryClientProvider>,
    )

    fireEvent.click(await screen.findByRole('button', { name: /Thu nốt 70% \(Tiền mặt\)/i }))

    await waitFor(() => {
      const keys = invalidateSpy.mock.calls.map((c) => c[0]?.queryKey)
      expect(keys).toContainEqual(['staff', 'bookings'])
      expect(keys).toContainEqual(['staff-booking', 'BK-20261220-STF2'])
      expect(keys).toContainEqual(['admin', 'bookings'])
      expect(keys).toContainEqual(['admin', 'booking', 'BK-20261220-STF2'])
    })
  })

  it('creates PayOS 70% balance payment link and displays Mở cổng PayOS anchor', async () => {
    setGroomerAuth()
    vi.spyOn(bookingApi, 'listStaffTodayBookings').mockResolvedValue([BOOKING_IN_PROGRESS_UNPAID])
    vi.spyOn(bookingApi, 'listStaffBookings').mockResolvedValue({
      items: [],
      meta: { page: 0, size: 20, total: 0 },
    })
    const balanceSpy = vi
      .spyOn(paymentApi, 'recordBookingBalancePayment')
      .mockResolvedValueOnce({
        payment: {
          id: 952,
          orderId: null,
          orderCode: null,
          bookingId: 602,
          bookingCode: 'BK-20261220-STF2',
          paymentType: 'BOOKING_BALANCE',
          provider: 'PAYOS',
          txnRef: 'BK-20261220-STF2-PAYOS',
          amount: 210000,
          status: 'PENDING',
          paidAt: null,
          createdAt: '2026-12-20T02:56:00Z',
        },
        paymentUrl: 'https://pay.payos.vn/web/staff-bal-70',
        qrCode: '000201010212...',
      })

    renderStaffBookingsPage()

    fireEvent.click(await screen.findByRole('button', { name: /Thu nốt 70% \(PayOS\)/i }))

    await waitFor(() => {
      expect(balanceSpy).toHaveBeenCalledWith('BK-20261220-STF2', 'PAYOS')
    })
    const payosLink = await screen.findByRole('link', { name: /Mở cổng PayOS/i })
    expect(payosLink.getAttribute('href')).toBe('https://pay.payos.vn/web/staff-bal-70')
  })
})
