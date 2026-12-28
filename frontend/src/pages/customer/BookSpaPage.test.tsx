import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { browserNavigation } from '../../lib/api'
import { bookingApi } from '../../lib/bookingApi'
import { paymentApi } from '../../lib/paymentApi'
import { petApi } from '../../lib/petApi'
import type {
  AvailabilityResponse,
  BookingDetail,
  ServiceQuote,
  ServiceSummary,
} from '../../types/booking'
import type { PetResponse } from '../../types/pet'
import { BookSpaPage } from './BookSpaPage'

const SAMPLE_SERVICES: ServiceSummary[] = [
  {
    id: 10,
    name: 'Tắm Spa Thư Giãn',
    type: 'SPA',
    description: 'Tắm thảo dược và sấy tạo kiểu',
    active: true,
    minPrice: 250000,
    maxPrice: 500000,
    minDurationMinutes: 60,
    priceRulesCount: 2,
  },
]

const SAMPLE_PETS: PetResponse[] = [
  {
    id: 21,
    ownerId: 10,
    name: 'Mochi',
    species: 'DOG',
    breed: 'Poodle',
    gender: 'FEMALE',
    birthDate: '2023-05-01',
    weightKg: 6.5,
    coatType: 'CURLY',
    allergenTags: [],
    allergies: null,
    healthNotes: null,
    avatarUrl: null,
    createdAt: '2026-12-01T08:00:00Z',
  },
  {
    id: 22,
    ownerId: 10,
    name: 'Bơ',
    species: 'CAT',
    breed: 'Anh lông ngắn',
    gender: 'MALE',
    birthDate: '2024-01-10',
    weightKg: null,
    coatType: 'SHORT',
    allergenTags: [],
    allergies: null,
    healthNotes: null,
    avatarUrl: null,
    createdAt: '2026-12-02T08:00:00Z',
  },
]

const SAMPLE_QUOTE: ServiceQuote = {
  serviceId: 10,
  serviceName: 'Tắm Spa Thư Giãn',
  serviceType: 'SPA',
  petId: 21,
  petName: 'Mochi',
  petSpecies: 'DOG',
  petWeightKg: 6.5,
  price: 300000,
  depositAmount: 90000,
  balanceAmount: 210000,
  durationMinutes: 60,
}

const SAMPLE_AVAILABILITY: AvailabilityResponse = {
  date: '2026-12-20',
  serviceId: 10,
  durationMinutes: 60,
  slots: [
    {
      startTime: '2026-12-20T02:00:00Z',
      endTime: '2026-12-20T03:00:00Z',
      label: '09:00 - 10:00',
      availableGroomers: [
        { id: 31, fullName: 'Minh Anh', email: 'minhanh@petcare.local' },
      ],
    },
    {
      startTime: '2026-12-20T03:30:00Z',
      endTime: '2026-12-20T04:30:00Z',
      label: '10:30 - 11:30',
      availableGroomers: [
        { id: 31, fullName: 'Minh Anh', email: 'minhanh@petcare.local' },
        { id: 32, fullName: 'Quốc Bảo', email: 'quocbao@petcare.local' },
      ],
    },
  ],
}

const SAMPLE_BOOKING_DETAIL: BookingDetail = {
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
  startTime: '2026-12-20T02:00:00Z',
  endTime: '2026-12-20T03:00:00Z',
  totalAmount: 300000,
  depositAmount: 90000,
  paidAmount: 0,
  remainingAmount: 300000,
  holdExpiresAt: '2026-12-19T14:00:00Z',
  note: 'Cắt móng nhẹ nhàng',
  canCancel: true,
  canReschedule: true,
  payments: [],
  createdAt: '2026-12-19T13:45:00Z',
  updatedAt: '2026-12-19T13:45:00Z',
}

function renderBookSpaPage(initialEntry = '/bookings/new?serviceId=10') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/bookings/new" element={<BookSpaPage />} />
          <Route path="/bookings/:code" element={<div>Trang chi tiết lịch hẹn</div>} />
          <Route path="/pets" element={<div>Trang thú cưng</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('BookSpaPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('loads quote with 30% deposit, selects slot, creates booking, and redirects to PayOS', async () => {
    vi.spyOn(bookingApi, 'listServices').mockResolvedValue(SAMPLE_SERVICES)
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    const quoteSpy = vi.spyOn(bookingApi, 'quoteService').mockResolvedValue(SAMPLE_QUOTE)
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue(SAMPLE_AVAILABILITY)
    const createSpy = vi.spyOn(bookingApi, 'createBooking').mockResolvedValue(SAMPLE_BOOKING_DETAIL)
    const payosSpy = vi.spyOn(paymentApi, 'createPayosPayment').mockResolvedValue({
      checkoutUrl: 'https://pay.payos.vn/web/spa-pay',
      qrCode: '000201010212...',
      paymentLinkId: 'link-spa-1',
      txnRef: '1734760000501',
      payosOrderCode: 1734760000501,
      amount: 90000,
      orderCode: null,
      bookingCode: 'BK-20261220-001',
    })
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    renderBookSpaPage()

    expect(await screen.findByText('300.000 ₫')).toBeTruthy()
    expect(screen.getByText('90.000 ₫')).toBeTruthy()
    expect(screen.getByText('210.000 ₫')).toBeTruthy()
    expect(quoteSpy).toHaveBeenCalledWith(10, 21)

    const slotBtn = await screen.findByRole('button', { name: /09:00 - 10:00/i })
    fireEvent.click(slotBtn)

    fireEvent.change(screen.getByLabelText(/Ghi chú/i), {
      target: { value: 'Cắt móng nhẹ nhàng' },
    })
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS/i }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledWith({
        petId: 21,
        serviceId: 10,
        startTime: '2026-12-20T02:00:00Z',
        groomerId: undefined,
        note: 'Cắt móng nhẹ nhàng',
      })
      expect(payosSpy).toHaveBeenCalledWith({ bookingCode: 'BK-20261220-001' })
      expect(assignSpy).toHaveBeenCalledWith('https://pay.payos.vn/web/spa-pay')
    })
  })

  it('shows Vietnamese SLOT_TAKEN feedback when createBooking returns 409 SLOT_TAKEN', async () => {
    vi.spyOn(bookingApi, 'listServices').mockResolvedValue(SAMPLE_SERVICES)
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    vi.spyOn(bookingApi, 'quoteService').mockResolvedValue(SAMPLE_QUOTE)
    const availSpy = vi
      .spyOn(bookingApi, 'getAvailability')
      .mockResolvedValue(SAMPLE_AVAILABILITY)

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
    vi.spyOn(bookingApi, 'createBooking').mockRejectedValueOnce(
      new AxiosError('Conflict', '409', config, null, response),
    )

    renderBookSpaPage()
    const slotBtn = await screen.findByRole('button', { name: /09:00 - 10:00/i })
    fireEvent.click(slotBtn)
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS/i }))

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toMatch(/vừa có người đặt/i)
    await waitFor(() => {
      expect(availSpy.mock.calls.length).toBeGreaterThanOrEqual(2)
    })
  })

  it('prompts user to update weightKg with link to /pets when selected pet is missing weight', async () => {
    vi.spyOn(bookingApi, 'listServices').mockResolvedValue(SAMPLE_SERVICES)
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[1]])
    const quoteSpy = vi.spyOn(bookingApi, 'quoteService')
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue(SAMPLE_AVAILABILITY)

    renderBookSpaPage()

    expect(await screen.findByText(/chưa có cân nặng/i)).toBeTruthy()
    const petsLink = screen.getByRole('link', { name: /Cập nhật hồ sơ thú cưng/i })
    expect(petsLink.getAttribute('href')).toBe('/pets/22')
    expect(quoteSpy).not.toHaveBeenCalled()
  })

  it('provides fallback link to /bookings/:code if PayOS payment link creation fails after booking creation', async () => {
    vi.spyOn(bookingApi, 'listServices').mockResolvedValue(SAMPLE_SERVICES)
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    vi.spyOn(bookingApi, 'quoteService').mockResolvedValue(SAMPLE_QUOTE)
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue(SAMPLE_AVAILABILITY)
    vi.spyOn(bookingApi, 'createBooking').mockResolvedValue(SAMPLE_BOOKING_DETAIL)
    vi.spyOn(paymentApi, 'createPayosPayment').mockRejectedValueOnce(new Error('PayOS timeout'))

    renderBookSpaPage()
    const slotBtn = await screen.findByRole('button', { name: /09:00 - 10:00/i })
    fireEvent.click(slotBtn)
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS/i }))

    const detailLink = await screen.findByRole('link', { name: /Xem chi tiết lịch hẹn/i })
    expect(detailLink.getAttribute('href')).toBe('/bookings/BK-20261220-001')
  })

  it('keeps newly selected service when ?serviceId is in URL and resets slot and fallback state', async () => {
    const secondService: ServiceSummary = {
      id: 11,
      name: 'Cắt Tỉa Tạo Kiểu',
      type: 'GROOMING',
      description: 'Cắt tỉa lông tạo kiểu theo giống',
      active: true,
      minPrice: 400000,
      maxPrice: 650000,
      minDurationMinutes: 90,
      priceRulesCount: 2,
    }
    const secondQuote: ServiceQuote = {
      serviceId: 11,
      serviceName: 'Cắt Tỉa Tạo Kiểu',
      serviceType: 'GROOMING',
      petId: 21,
      petName: 'Mochi',
      petSpecies: 'DOG',
      petWeightKg: 6.5,
      price: 450000,
      depositAmount: 135000,
      balanceAmount: 315000,
      durationMinutes: 90,
    }
    const secondAvailability: AvailabilityResponse = {
      date: '2026-12-20',
      serviceId: 11,
      durationMinutes: 90,
      slots: [
        {
          startTime: '2026-12-20T07:00:00Z',
          endTime: '2026-12-20T08:30:00Z',
          label: '14:00 - 15:30',
          availableGroomers: [
            { id: 32, fullName: 'Quốc Bảo', email: 'quocbao@petcare.local' },
          ],
        },
      ],
    }

    vi.spyOn(bookingApi, 'listServices').mockResolvedValue([SAMPLE_SERVICES[0], secondService])
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    const quoteSpy = vi.spyOn(bookingApi, 'quoteService').mockImplementation(async (serviceId) => {
      return serviceId === 11 ? secondQuote : SAMPLE_QUOTE
    })
    const availSpy = vi
      .spyOn(bookingApi, 'getAvailability')
      .mockImplementation(async (params) => {
        return params.serviceId === 11 ? secondAvailability : SAMPLE_AVAILABILITY
      })

    renderBookSpaPage('/bookings/new?serviceId=10')

    expect(await screen.findByText('300.000 ₫')).toBeTruthy()
    const serviceSelect = screen.getByLabelText(/Dịch vụ Spa/i) as HTMLSelectElement
    expect(serviceSelect.value).toBe('10')

    fireEvent.click(await screen.findByRole('button', { name: /09:00 - 10:00/i }))
    const submitBtn = screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS/i }) as HTMLButtonElement
    expect(submitBtn.disabled).toBe(false)

    fireEvent.change(serviceSelect, { target: { value: '11' } })

    await waitFor(() => {
      expect(serviceSelect.value).toBe('11')
      expect(quoteSpy).toHaveBeenCalledWith(11, 21)
      expect(availSpy).toHaveBeenCalledWith(expect.objectContaining({ serviceId: 11 }))
    })
    expect(await screen.findByText('450.000 ₫')).toBeTruthy()
    expect(await screen.findByRole('button', { name: /14:00 - 15:30/i })).toBeTruthy()
    expect(serviceSelect.value).toBe('11')
    expect(submitBtn.disabled).toBe(true)
  })

  it('retries PayOS payment link creation using createdFallbackCode without creating a duplicate booking', async () => {
    vi.spyOn(bookingApi, 'listServices').mockResolvedValue(SAMPLE_SERVICES)
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    vi.spyOn(bookingApi, 'quoteService').mockResolvedValue(SAMPLE_QUOTE)
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue(SAMPLE_AVAILABILITY)
    const createSpy = vi.spyOn(bookingApi, 'createBooking').mockResolvedValue(SAMPLE_BOOKING_DETAIL)
    const payosSpy = vi
      .spyOn(paymentApi, 'createPayosPayment')
      .mockRejectedValueOnce(new Error('PayOS timeout'))
      .mockResolvedValueOnce({
        checkoutUrl: 'https://pay.payos.vn/web/retry-pay',
        qrCode: '000201010212...',
        paymentLinkId: 'link-retry-2',
        txnRef: '1734760000502',
        payosOrderCode: 1734760000502,
        amount: 90000,
        orderCode: null,
        bookingCode: 'BK-20261220-001',
      })
    const assignSpy = vi.spyOn(browserNavigation, 'assign').mockImplementation(() => {})

    renderBookSpaPage()

    fireEvent.click(await screen.findByRole('button', { name: /09:00 - 10:00/i }))
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS/i }))

    expect(await screen.findByRole('link', { name: /Xem chi tiết lịch hẹn/i })).toBeTruthy()
    const retryBtn = await screen.findByRole('button', { name: /Thử lại thanh toán cọc PayOS/i })
    expect((retryBtn as HTMLButtonElement).disabled).toBe(false)
    expect(createSpy).toHaveBeenCalledTimes(1)
    expect(payosSpy).toHaveBeenCalledTimes(1)

    fireEvent.click(retryBtn)

    await waitFor(() => {
      expect(payosSpy).toHaveBeenCalledTimes(2)
      expect(payosSpy).toHaveBeenLastCalledWith({ bookingCode: 'BK-20261220-001' })
      expect(assignSpy).toHaveBeenCalledWith('https://pay.payos.vn/web/retry-pay')
    })
    expect(createSpy).toHaveBeenCalledTimes(1)
  })

  it('resets createdFallbackCode when switching to a different service after PayOS failure', async () => {
    const secondService: ServiceSummary = {
      id: 11,
      name: 'Cắt Tỉa Tạo Kiểu',
      type: 'GROOMING',
      description: 'Cắt tỉa lông tạo kiểu theo giống',
      active: true,
      minPrice: 400000,
      maxPrice: 650000,
      minDurationMinutes: 90,
      priceRulesCount: 2,
    }

    vi.spyOn(bookingApi, 'listServices').mockResolvedValue([SAMPLE_SERVICES[0], secondService])
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    vi.spyOn(bookingApi, 'quoteService').mockResolvedValue(SAMPLE_QUOTE)
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue(SAMPLE_AVAILABILITY)
    vi.spyOn(bookingApi, 'createBooking').mockResolvedValue(SAMPLE_BOOKING_DETAIL)
    vi.spyOn(paymentApi, 'createPayosPayment').mockRejectedValueOnce(new Error('PayOS timeout'))

    renderBookSpaPage('/bookings/new?serviceId=10')

    fireEvent.click(await screen.findByRole('button', { name: /09:00 - 10:00/i }))
    fireEvent.click(screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS/i }))

    expect(await screen.findByRole('button', { name: /Thử lại thanh toán cọc PayOS/i })).toBeTruthy()
    expect(screen.getByRole('link', { name: /Xem chi tiết lịch hẹn/i })).toBeTruthy()

    fireEvent.change(screen.getByLabelText(/Dịch vụ Spa/i), { target: { value: '11' } })

    await waitFor(() => {
      expect(screen.queryByRole('link', { name: /Xem chi tiết lịch hẹn/i })).toBeNull()
      expect(
        screen.getByRole('button', { name: /Đặt lịch & Thanh toán cọc PayOS \(30%\)/i }),
      ).toBeTruthy()
    })
  })

  it('keeps active groomer options selectable in filter dropdown even when selected day has zero slots', async () => {
    vi.spyOn(bookingApi, 'listServices').mockResolvedValue(SAMPLE_SERVICES)
    vi.spyOn(petApi, 'listPets').mockResolvedValue([SAMPLE_PETS[0]])
    vi.spyOn(bookingApi, 'quoteService').mockResolvedValue(SAMPLE_QUOTE)
    vi.spyOn(bookingApi, 'getAvailability').mockResolvedValue({
      date: '2026-12-24',
      serviceId: 10,
      durationMinutes: 60,
      slots: [],
      groomers: [
        { id: 2, fullName: 'Groomer 1', email: 'groomer1@mochipet.com' },
        { id: 3, fullName: 'Groomer 2', email: 'groomer2@mochipet.com' },
      ],
    })

    renderBookSpaPage('/bookings/new?serviceId=10')

    const groomerSelect = (await screen.findByLabelText(/Lọc Groomer ưu tiên/i)) as HTMLSelectElement
    expect(await screen.findByRole('option', { name: 'Groomer 1' })).toBeTruthy()
    expect(screen.getByRole('option', { name: 'Groomer 2' })).toBeTruthy()

    fireEvent.change(groomerSelect, { target: { value: '2' } })
    expect(
      await screen.findByText(/Groomer đã chọn chưa có ca làm hoặc không còn khung giờ trống/i),
    ).toBeTruthy()
  })
})
