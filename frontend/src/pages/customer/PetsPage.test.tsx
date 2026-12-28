import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { petApi } from '../../lib/petApi'
import { useAuthStore } from '../../stores/authStore'
import type { PetResponse } from '../../types/pet'
import { PetsPage } from './PetsPage'

const SAMPLE_PETS: PetResponse[] = [
  {
    id: 11,
    ownerId: 2,
    name: 'Mochi',
    species: 'DOG',
    breed: 'Corgi',
    gender: 'FEMALE',
    birthDate: '2024-03-10',
    weightKg: 9.5,
    coatType: 'SHORT',
    allergenTags: ['CHICKEN', 'DAIRY'],
    allergies: 'Nhạy cảm nhẹ với đạm gà',
    healthNotes: 'Năng động, ăn uống tốt',
    avatarUrl: null,
    createdAt: '2026-12-18T00:00:00Z',
  },
  {
    id: 12,
    ownerId: 2,
    name: 'Bông',
    species: 'CAT',
    breed: 'Anh lông ngắn',
    gender: 'MALE',
    birthDate: '2023-08-01',
    weightKg: 4.2,
    coatType: 'SHORT',
    allergenTags: [],
    allergies: null,
    healthNotes: null,
    avatarUrl: 'https://cdn.example.com/bong.jpg',
    createdAt: '2026-12-17T00:00:00Z',
  },
]

function renderPetsPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return {
    client,
    ...render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={['/pets']}>
          <Routes>
            <Route path="/pets" element={<PetsPage />} />
            <Route path="/pets/:id" element={<div>Pet Detail Route</div>} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    ),
  }
}

describe('PetsPage', () => {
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

  it('shows loading state then renders pet list with allergen tags from petApi', async () => {
    let resolvePets!: (pets: PetResponse[]) => void
    vi.spyOn(petApi, 'listPets').mockReturnValueOnce(
      new Promise<PetResponse[]>((resolve) => {
        resolvePets = resolve
      }),
    )

    renderPetsPage()

    expect(screen.getByText(/Đang tải danh sách thú cưng/i)).toBeTruthy()

    resolvePets(SAMPLE_PETS)

    expect(await screen.findByText('Mochi')).toBeTruthy()
    expect(screen.getByText('Bông')).toBeTruthy()
    expect(screen.getByText(/Corgi/)).toBeTruthy()
    expect(screen.getByText(/9\.5\s*kg/i)).toBeTruthy()
    expect(screen.getByText('Thịt gà')).toBeTruthy()
    expect(screen.getByText('Sữa')).toBeTruthy()
  })

  it('shows empty state when customer has no pets', async () => {
    vi.spyOn(petApi, 'listPets').mockResolvedValueOnce([])

    renderPetsPage()

    expect(await screen.findByText(/Bạn chưa có hồ sơ thú cưng nào/i)).toBeTruthy()
  })

  it('shows error banner when listPets fails', async () => {
    vi.spyOn(petApi, 'listPets').mockRejectedValueOnce(new Error('Không thể tải danh sách thú cưng'))

    renderPetsPage()

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Không thể tải danh sách thú cưng')
    })
  })

  it('creates a new pet with selected allergen tags', async () => {
    vi.spyOn(petApi, 'listPets')
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([SAMPLE_PETS[0]])

    const createSpy = vi.spyOn(petApi, 'createPet').mockResolvedValueOnce(SAMPLE_PETS[0])

    renderPetsPage()

    await screen.findByText(/Bạn chưa có hồ sơ thú cưng nào/i)

    fireEvent.click(screen.getByRole('button', { name: /Thêm thú cưng/i }))

    fireEvent.change(screen.getByLabelText(/Tên thú cưng/i), { target: { value: 'Mochi' } })
    fireEvent.change(screen.getByLabelText(/Loài/i), { target: { value: 'DOG' } })
    fireEvent.change(screen.getByLabelText(/Giống/i), { target: { value: 'Corgi' } })
    fireEvent.change(screen.getByLabelText(/Cân nặng/i), { target: { value: '9.5' } })

    fireEvent.click(screen.getByRole('button', { name: 'Thịt gà' }))
    fireEvent.click(screen.getByRole('button', { name: 'Sữa' }))

    fireEvent.click(screen.getByRole('button', { name: /Lưu hồ sơ thú cưng/i }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledTimes(1)
    })

    expect(createSpy.mock.calls[0][0]).toMatchObject({
      name: 'Mochi',
      species: 'DOG',
      breed: 'Corgi',
      weightKg: 9.5,
      allergenTags: ['CHICKEN', 'DAIRY'],
    })

    expect(await screen.findByText('Mochi')).toBeTruthy()
  })

  it('soft deletes a pet after confirmation', async () => {
    vi.spyOn(petApi, 'listPets')
      .mockResolvedValueOnce(SAMPLE_PETS)
      .mockResolvedValueOnce([SAMPLE_PETS[1]])

    const deleteSpy = vi.spyOn(petApi, 'deletePet').mockResolvedValueOnce()

    renderPetsPage()

    await screen.findByText('Mochi')

    const deleteButtons = screen.getAllByRole('button', { name: /Xóa/i })
    fireEvent.click(deleteButtons[0])
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận xóa/i }))

    await waitFor(() => {
      expect(deleteSpy).toHaveBeenCalledWith(11)
    })
  })

  it('shows visible error alert when deletePet fails while create/edit form is closed', async () => {
    vi.spyOn(petApi, 'listPets').mockResolvedValueOnce(SAMPLE_PETS)
    vi.spyOn(petApi, 'deletePet').mockRejectedValueOnce(new Error('Không thể xóa hồ sơ thú cưng lúc này'))

    renderPetsPage()

    await screen.findByText('Mochi')

    const deleteButtons = screen.getAllByRole('button', { name: /Xóa/i })
    fireEvent.click(deleteButtons[0])
    fireEvent.click(screen.getByRole('button', { name: /Xác nhận xóa/i }))

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('Không thể xóa hồ sơ thú cưng lúc này')
    })

    // Error clears when user dismisses/cancels confirmation or opens form
    fireEvent.click(screen.getByRole('button', { name: /Đóng thông báo lỗi/i }))
    expect(screen.queryByRole('alert')).toBeNull()
  })
})
