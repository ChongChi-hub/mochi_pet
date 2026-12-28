import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { bookingApi } from '../../lib/bookingApi'
import type { ServiceDetail } from '../../types/booking'
import { AdminServicesPage } from './AdminServicesPage'

const SEEDED_SERVICE: ServiceDetail = {
  id: 1,
  name: 'Tắm Vệ Sinh Giáng Sinh',
  type: 'SPA',
  description: 'Gói tắm spa chuẩn Mochi Pet',
  active: true,
  createdAt: '2026-12-19T00:00:00Z',
  priceRules: [
    {
      id: 101,
      serviceId: 1,
      species: 'DOG',
      minWeightKg: 5.01,
      maxWeightKg: 15.0,
      price: 240000,
      durationMinutes: 90,
    },
  ],
}

function renderAdminServicesPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminServicesPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminServicesPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('allows editing and submitting a seeded 5.01-15.00 kg price rule without HTML5 stepMismatch', async () => {
    vi.spyOn(bookingApi, 'listAdminServices').mockResolvedValue([SEEDED_SERVICE])
    vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue([])
    const updateRuleSpy = vi.spyOn(bookingApi, 'updatePriceRule').mockResolvedValue({
      ...SEEDED_SERVICE.priceRules[0],
      price: 260000,
    })

    renderAdminServicesPage()

    const editBtn = await screen.findByRole('button', { name: 'Sửa giá' })
    fireEvent.click(editBtn)

    const minInput = screen.getByDisplayValue('5.01') as HTMLInputElement
    const maxInput = screen.getByDisplayValue('15') as HTMLInputElement
    const priceInput = screen.getByDisplayValue('240000') as HTMLInputElement
    const form = minInput.closest('form') as HTMLFormElement

    expect(minInput.step).toBe('0.01')
    expect(maxInput.step).toBe('0.01')
    expect(minInput.max).toBe('999.99')
    expect(maxInput.max).toBe('999.99')
    expect(minInput.validity.stepMismatch).toBe(false)
    expect(minInput.checkValidity()).toBe(true)
    expect(maxInput.checkValidity()).toBe(true)
    expect(form.checkValidity()).toBe(true)

    fireEvent.change(maxInput, { target: { value: '1000' } })
    expect(maxInput.validity.rangeOverflow).toBe(true)
    expect(maxInput.checkValidity()).toBe(false)

    fireEvent.change(maxInput, { target: { value: '15' } })
    fireEvent.change(priceInput, { target: { value: '260000' } })
    expect(form.checkValidity()).toBe(true)

    fireEvent.click(screen.getByRole('button', { name: 'Lưu bậc giá' }))

    await waitFor(() => {
      expect(updateRuleSpy).toHaveBeenCalledWith(101, {
        serviceId: 1,
        species: 'DOG',
        minWeightKg: 5.01,
        maxWeightKg: 15,
        price: 260000,
        durationMinutes: 90,
      })
    })
    expect(await screen.findByText('Đã lưu quy tắc giá theo loài & cân nặng.')).toBeTruthy()
  })

  it('deletes a price rule and deletes a service after inline confirmation', async () => {
    vi.spyOn(bookingApi, 'listAdminServices').mockResolvedValue([SEEDED_SERVICE])
    vi.spyOn(bookingApi, 'listGroomers').mockResolvedValue([])
    const deleteRuleSpy = vi.spyOn(bookingApi, 'deletePriceRule').mockResolvedValue()
    const deleteServiceSpy = vi.spyOn(bookingApi, 'deleteAdminService').mockResolvedValue()

    renderAdminServicesPage()

    const deleteRuleBtn = await screen.findByRole('button', { name: 'Xóa bậc giá 101' })
    fireEvent.click(deleteRuleBtn)
    await waitFor(() => {
      expect(deleteRuleSpy).toHaveBeenCalledWith(101)
    })
    expect(await screen.findByText('Đã xóa bậc giá dịch vụ.')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Xóa dịch vụ Tắm Vệ Sinh Giáng Sinh' }))
    expect(deleteServiceSpy).not.toHaveBeenCalled()

    fireEvent.click(screen.getByRole('button', { name: 'Xác nhận xóa' }))
    await waitFor(() => {
      expect(deleteServiceSpy).toHaveBeenCalledWith(1)
    })
    expect(await screen.findByText('Đã xóa dịch vụ Spa thành công.')).toBeTruthy()
  })
})
