import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { bookingApi } from '../lib/bookingApi'
import { paymentApi } from '../lib/paymentApi'
import { petApi } from '../lib/petApi'
import { useAuthStore } from '../stores/authStore'
import type { BookingDetail, BookingSummary } from '../types/booking'
import type { PetResponse } from '../types/pet'
import { StaffBookingsPage } from './StaffBookingsPage'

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
  afterEach(() => {
    cleanup()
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
})
