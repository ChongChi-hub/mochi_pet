import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { branchApi } from '../../lib/branchApi'
import type { BranchResponse } from '../../types/branch'
import { AdminBranchesPage } from './AdminBranchesPage'

const BRANCHES: BranchResponse[] = [
  {
    id: 1,
    name: 'Mochi Pet HQ',
    isHeadquarters: true,
    address: '123 Nguyễn Huệ, Quận 1, TP.HCM',
    phone: '02838221100',
    latitude: 10.7769,
    longitude: 106.7009,
    isActive: true,
    createdAt: '2026-12-20T00:00:00Z',
    updatedAt: '2026-12-20T00:00:00Z',
  },
  {
    id: 2,
    name: 'Mochi Pet Phú Nhuận',
    isHeadquarters: false,
    address: '88 Phan Xích Long, Phú Nhuận, TP.HCM',
    phone: '02839998877',
    latitude: 10.7992,
    longitude: 106.6874,
    isActive: false,
    createdAt: '2026-12-20T00:00:00Z',
    updatedAt: '2026-12-20T00:00:00Z',
  },
]

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminBranchesPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminBranchesPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders HQ and branch cards with badges and supports address search + create', async () => {
    vi.spyOn(branchApi, 'listAdminBranches').mockResolvedValue(BRANCHES)
    const createSpy = vi.spyOn(branchApi, 'createBranch').mockResolvedValue({
      id: 3,
      name: 'Mochi Pet Quận 7',
      isHeadquarters: false,
      address: '101 Nguyễn Văn Linh, Quận 7, TP.HCM',
      phone: '02854112233',
      latitude: 10.7295,
      longitude: 106.7218,
      isActive: true,
      createdAt: '2026-12-23T00:00:00Z',
      updatedAt: '2026-12-23T00:00:00Z',
    })

    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue({
      ok: true,
      json: async () => [
        {
          place_id: 9001,
          display_name: '101 Nguyễn Văn Linh, Quận 7, TP.HCM',
          lat: '10.729500',
          lon: '106.721800',
        },
      ],
    } as Response)

    renderPage()

    expect(await screen.findByText('Mochi Pet HQ')).toBeTruthy()
    expect(screen.getByText('Mochi Pet Phú Nhuận')).toBeTruthy()
    expect(screen.getAllByText('Cơ sở chính (HQ)').length).toBeGreaterThanOrEqual(1)
    expect(screen.getAllByText('Tạm ngưng').length).toBeGreaterThanOrEqual(1)

    const mapSearchInput = await screen.findByLabelText('Tìm địa chỉ trên bản đồ')
    fireEvent.change(mapSearchInput, { target: { value: 'Nguyễn Văn Linh' } })
    fireEvent.click(screen.getByRole('button', { name: 'Tìm trên bản đồ' }))

    await waitFor(() => {
      expect(fetchSpy).toHaveBeenCalled()
    })

    const resultBtn = await screen.findByRole('button', {
      name: '101 Nguyễn Văn Linh, Quận 7, TP.HCM',
    })
    fireEvent.click(resultBtn)

    fireEvent.change(screen.getByLabelText('Tên chi nhánh'), {
      target: { value: 'Mochi Pet Quận 7' },
    })
    fireEvent.change(screen.getByLabelText('Số điện thoại'), {
      target: { value: '02854112233' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Thêm chi nhánh' }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledWith({
        name: 'Mochi Pet Quận 7',
        address: '101 Nguyễn Văn Linh, Quận 7, TP.HCM',
        phone: '02854112233',
        latitude: 10.7295,
        longitude: 106.7218,
        isHeadquarters: false,
        isActive: true,
      })
    })
    expect(await screen.findByText('Đã thêm chi nhánh "Mochi Pet Quận 7".')).toBeTruthy()
  })

  it('supports toggling active status and 2-step delete confirmation', async () => {
    vi.spyOn(branchApi, 'listAdminBranches').mockResolvedValue([BRANCHES[1]])
    const updateSpy = vi.spyOn(branchApi, 'updateBranch').mockResolvedValue({
      ...BRANCHES[1],
      isActive: true,
    })
    const deleteSpy = vi.spyOn(branchApi, 'deleteBranch').mockResolvedValue()

    renderPage()

    expect(await screen.findByText('Mochi Pet Phú Nhuận')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Kích hoạt' }))
    await waitFor(() => {
      expect(updateSpy).toHaveBeenCalledWith(2, {
        name: 'Mochi Pet Phú Nhuận',
        address: '88 Phan Xích Long, Phú Nhuận, TP.HCM',
        phone: '02839998877',
        latitude: 10.7992,
        longitude: 106.6874,
        isHeadquarters: false,
        isActive: true,
      })
    })

    fireEvent.click(screen.getByRole('button', { name: 'Xóa' }))
    expect(deleteSpy).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xóa' }))

    await waitFor(() => {
      expect(deleteSpy).toHaveBeenCalledWith(2)
    })
    expect(await screen.findByText('Đã xóa chi nhánh thành công.')).toBeTruthy()
  })
})
