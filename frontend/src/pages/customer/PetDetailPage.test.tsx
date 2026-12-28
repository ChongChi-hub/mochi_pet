import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { petApi } from '../../lib/petApi'
import { uploadApi } from '../../lib/uploadApi'
import { useAuthStore } from '../../stores/authStore'
import type { PetReminderResponse, PetResponse, VaccinationResponse } from '../../types/pet'
import { PetDetailPage } from './PetDetailPage'

const SAMPLE_PET: PetResponse = {
  id: 11,
  ownerId: 2,
  name: 'Mochi',
  species: 'DOG',
  breed: 'Corgi',
  gender: 'FEMALE',
  birthDate: '2024-03-10',
  weightKg: 9.5,
  coatType: 'SHORT',
  allergenTags: ['CHICKEN'],
  allergies: 'Tránh thức ăn chứa gà',
  healthNotes: 'Khỏe mạnh',
  avatarUrl: null,
  createdAt: '2026-12-18T00:00:00Z',
}

const SAMPLE_VACCINATIONS: VaccinationResponse[] = [
  {
    id: 101,
    petId: 11,
    vaccineName: 'Vắc-xin 7 bệnh',
    type: 'VACCINE',
    vaccinatedAt: '2026-01-10',
    nextDueAt: '2027-01-10',
    imageUrl: 'https://res.cloudinary.com/demo/image/upload/v1/vax.jpg',
    source: 'MANUAL',
    note: 'Tiêm nhắc lần 1',
    createdAt: '2026-01-10T09:00:00Z',
  },
]

const SAMPLE_REMINDERS: PetReminderResponse[] = [
  {
    vaccinationId: 101,
    vaccineName: 'Vắc-xin 7 bệnh',
    type: 'VACCINE',
    nextDueAt: '2026-12-22',
    daysRemaining: 4,
    status: 'DUE_SOON',
  },
]

function renderPetDetail(petId = '11') {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return {
    client,
    ...render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={[`/pets/${petId}`]}>
          <Routes>
            <Route path="/pets" element={<div>Pets List Route</div>} />
            <Route path="/pets/:id" element={<PetDetailPage />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    ),
  }
}

describe('PetDetailPage', () => {
  beforeEach(() => {
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-customer',
      refreshToken: 'rt-customer',
      expiresInSeconds: 900,
      user: {
        id: 2,
        email: 'customer@petcare.local',
        fullName: 'Nguyễn Minh',
        phone: '0901112233',
        avatarUrl: null,
        role: 'CUSTOMER',
        status: 'ACTIVE',
      },
    })
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('shows loading state then renders pet profile, reminders, and vaccination timeline', async () => {
    let resolvePet!: (pet: PetResponse) => void
    vi.spyOn(petApi, 'getPet').mockReturnValueOnce(
      new Promise<PetResponse>((resolve) => {
        resolvePet = resolve
      }),
    )
    vi.spyOn(petApi, 'listVaccinations').mockResolvedValueOnce(SAMPLE_VACCINATIONS)
    vi.spyOn(petApi, 'listReminders').mockResolvedValueOnce(SAMPLE_REMINDERS)

    renderPetDetail()

    expect(screen.getByText(/Đang tải hồ sơ thú cưng/i)).toBeTruthy()

    resolvePet(SAMPLE_PET)

    expect(await screen.findByRole('heading', { name: 'Mochi' })).toBeTruthy()
    expect(screen.getAllByText('Vắc-xin 7 bệnh').length).toBeGreaterThanOrEqual(1)
    expect(screen.getByText(/Sắp đến hạn/i)).toBeTruthy()
    expect(screen.getByText(/Còn 4 ngày/i)).toBeTruthy()
    expect(screen.getByText('Tiêm nhắc lần 1')).toBeTruthy()
  })

  it('shows empty vaccination state and error banner when pet fetch fails', async () => {
    vi.spyOn(petApi, 'getPet').mockRejectedValueOnce(new Error('Không tìm thấy hồ sơ thú cưng'))
    vi.spyOn(petApi, 'listVaccinations').mockResolvedValueOnce([])
    vi.spyOn(petApi, 'listReminders').mockResolvedValueOnce([])

    renderPetDetail()

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Không tìm thấy hồ sơ thú cưng')
    })
  })

  it('renders empty state when pet has no vaccinations or reminders', async () => {
    vi.spyOn(petApi, 'getPet').mockResolvedValueOnce(SAMPLE_PET)
    vi.spyOn(petApi, 'listVaccinations').mockResolvedValueOnce([])
    vi.spyOn(petApi, 'listReminders').mockResolvedValueOnce([])

    renderPetDetail()

    expect(await screen.findByText(/Chưa có lịch sử tiêm phòng hoặc tẩy giun/i)).toBeTruthy()
    expect(screen.getByText(/Chưa có mốc nhắc nào sắp tới/i)).toBeTruthy()
  })

  it('adds a vaccination record and refreshes timeline & reminders', async () => {
    const createdVax: VaccinationResponse = {
      id: 102,
      petId: 11,
      vaccineName: 'Tẩy giun Drontal',
      type: 'DEWORMING',
      vaccinatedAt: '2026-12-18',
      nextDueAt: '2027-03-18',
      imageUrl: null,
      source: 'MANUAL',
      note: 'Uống sau ăn',
      createdAt: '2026-12-18T10:00:00Z',
    }

    vi.spyOn(petApi, 'getPet').mockResolvedValue(SAMPLE_PET)
    vi.spyOn(petApi, 'listVaccinations')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([createdVax])
    vi.spyOn(petApi, 'listReminders')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        {
          vaccinationId: 102,
          vaccineName: 'Tẩy giun Drontal',
          type: 'DEWORMING',
          nextDueAt: '2027-03-18',
          daysRemaining: 90,
          status: 'UPCOMING',
        },
      ])

    const createVaxSpy = vi.spyOn(petApi, 'createVaccination').mockResolvedValueOnce(createdVax)

    renderPetDetail()

    await screen.findByText(/Chưa có lịch sử tiêm phòng hoặc tẩy giun/i)

    fireEvent.click(screen.getByRole('button', { name: /Thêm mũi tiêm \/ tẩy giun/i }))

    fireEvent.change(screen.getByLabelText(/Tên vắc-xin \/ thuốc/i), {
      target: { value: 'Tẩy giun Drontal' },
    })
    fireEvent.change(screen.getByLabelText(/Phân loại/i), {
      target: { value: 'DEWORMING' },
    })
    fireEvent.change(screen.getByLabelText(/Ngày thực hiện/i), {
      target: { value: '2026-12-18' },
    })
    fireEvent.change(screen.getByLabelText(/Ghi chú/i), {
      target: { value: 'Uống sau ăn' },
    })

    fireEvent.click(screen.getByRole('button', { name: /Lưu lịch sử tiêm/i }))

    await waitFor(() => {
      expect(createVaxSpy).toHaveBeenCalledTimes(1)
    })

    expect(createVaxSpy.mock.calls[0]).toEqual([
      11,
      {
        vaccineName: 'Tẩy giun Drontal',
        type: 'DEWORMING',
        vaccinatedAt: '2026-12-18',
        nextDueAt: undefined,
        imageUrl: undefined,
        source: 'MANUAL',
        note: 'Uống sau ăn',
      },
    ])

    expect(await screen.findAllByText('Tẩy giun Drontal')).toBeTruthy()
  })

  it('uploads pet avatar via uploadApi and updates avatarUrl', async () => {
    const updatedPet: PetResponse = {
      ...SAMPLE_PET,
      avatarUrl: 'https://res.cloudinary.com/mochi/image/upload/v1/mochi.png',
    }

    vi.spyOn(petApi, 'getPet').mockResolvedValueOnce(SAMPLE_PET)
    vi.spyOn(petApi, 'listVaccinations').mockResolvedValueOnce([])
    vi.spyOn(petApi, 'listReminders').mockResolvedValueOnce([])

    const uploadSpy = vi
      .spyOn(uploadApi, 'uploadImage')
      .mockResolvedValueOnce('https://res.cloudinary.com/mochi/image/upload/v1/mochi.png')
    const avatarSpy = vi.spyOn(petApi, 'updatePetAvatar').mockResolvedValueOnce(updatedPet)

    renderPetDetail()

    await screen.findByRole('heading', { name: 'Mochi' })

    const file = new File(['avatar-bytes'], 'mochi.png', { type: 'image/png' })
    const fileInput = screen.getByLabelText(/Tải ảnh đại diện/i)
    fireEvent.change(fileInput, { target: { files: [file] } })

    await waitFor(() => {
      expect(uploadSpy).toHaveBeenCalledWith(file, 'pets')
      expect(avatarSpy).toHaveBeenCalledWith(
        11,
        'https://res.cloudinary.com/mochi/image/upload/v1/mochi.png',
      )
    })
  })

  it('shows visible error alert when deleteVaccination fails while vaccination form is closed', async () => {
    vi.spyOn(petApi, 'getPet').mockResolvedValueOnce(SAMPLE_PET)
    vi.spyOn(petApi, 'listVaccinations').mockResolvedValueOnce(SAMPLE_VACCINATIONS)
    vi.spyOn(petApi, 'listReminders').mockResolvedValueOnce(SAMPLE_REMINDERS)
    vi.spyOn(petApi, 'deleteVaccination').mockRejectedValueOnce(
      new Error('Không thể xóa bản ghi tiêm phòng lúc này'),
    )

    renderPetDetail()

    await screen.findByRole('heading', { name: 'Mochi' })

    fireEvent.click(screen.getByRole('button', { name: 'Xóa' }))
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xóa' }))

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain(
        'Không thể xóa bản ghi tiêm phòng lúc này',
      )
    })

    fireEvent.click(screen.getByRole('button', { name: /Đóng thông báo lỗi/i }))
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('renders scheduled reminder channels, statuses, and localized VN timestamps when provided', async () => {
    const remindersWithSchedule: PetReminderResponse[] = [
      {
        vaccinationId: 101,
        vaccineName: 'Vắc-xin 7 bệnh',
        type: 'VACCINE',
        nextDueAt: '2026-12-25',
        daysRemaining: 4,
        status: 'DUE_SOON',
        scheduledReminders: [
          {
            id: 501,
            remindAt: '2026-12-21T02:00:00Z',
            channel: 'EMAIL',
            status: 'SENT',
            sentAt: '2026-12-21T02:01:30Z',
          },
          {
            id: 502,
            remindAt: '2026-12-24T02:00:00Z',
            channel: 'IN_APP',
            status: 'PENDING',
            sentAt: null,
          },
          {
            id: 503,
            remindAt: '2026-12-23T02:00:00Z',
            channel: 'EMAIL',
            status: 'FAILED',
            sentAt: null,
          },
          {
            id: 504,
            remindAt: '2026-12-22T02:00:00Z',
            channel: 'IN_APP',
            status: 'CANCELLED',
            sentAt: null,
          },
        ],
      },
    ]

    vi.spyOn(petApi, 'getPet').mockResolvedValueOnce(SAMPLE_PET)
    vi.spyOn(petApi, 'listVaccinations').mockResolvedValueOnce(SAMPLE_VACCINATIONS)
    vi.spyOn(petApi, 'listReminders').mockResolvedValueOnce(remindersWithSchedule)

    renderPetDetail()

    await screen.findByRole('heading', { name: 'Mochi' })

    expect(screen.getByText('Lịch nhắc tự động')).toBeTruthy()
    expect(screen.getAllByText('Email').length).toBe(2)
    expect(screen.getAllByText('Trong ứng dụng').length).toBe(2)
    expect(screen.getByText('Đã gửi')).toBeTruthy()
    expect(screen.getByText('Đã lên lịch')).toBeTruthy()
    expect(screen.getByText('Gửi lỗi')).toBeTruthy()
    expect(screen.getByText('Đã hủy')).toBeTruthy()
    // Asia/Ho_Chi_Minh (+07:00): 2026-12-21T02:01:30Z -> 09:01 21/12/2026
    expect(screen.getByText(/09:01/)).toBeTruthy()
  })
})
