import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { voucherApi } from '../../lib/voucherApi'
import type { VoucherResponse } from '../../types/voucher'
import { AdminVouchersPage } from './AdminVouchersPage'

const SAMPLE_VOUCHER: VoucherResponse = {
  id: 10,
  code: 'MOCHI15',
  name: 'Giảm 15% mùa lễ',
  description: 'Áp dụng cho đơn hàng từ 300k',
  discountType: 'PERCENT',
  discountValue: 15,
  maxDiscountAmount: 50000,
  minOrderAmount: 300000,
  usageLimit: 100,
  usedCount: 25,
  remainingCount: 75,
  startsAt: '2026-12-01T00:00:00Z',
  endsAt: '2026-12-31T23:59:00Z',
  isActive: true,
  createdAt: '2026-12-01T00:00:00Z',
  updatedAt: '2026-12-01T00:00:00Z',
}

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminVouchersPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminVouchersPage', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders voucher progress bar and remainingCount, and toggles active status', async () => {
    vi.spyOn(voucherApi, 'listAdminVouchers').mockResolvedValue([SAMPLE_VOUCHER])
    const statusSpy = vi.spyOn(voucherApi, 'updateVoucherStatus').mockResolvedValue({
      ...SAMPLE_VOUCHER,
      isActive: false,
    })

    renderPage()

    expect(await screen.findByText('MOCHI15')).toBeTruthy()
    expect(screen.getByText('Đã dùng: 25 / 100')).toBeTruthy()
    expect(screen.getByText('Còn lại: 75')).toBeTruthy()

    const progress = screen.getByRole('progressbar', { name: 'Tỉ lệ sử dụng MOCHI15' })
    expect(progress.getAttribute('aria-valuenow')).toBe('25')
    expect(progress.getAttribute('aria-valuemax')).toBe('100')

    fireEvent.click(screen.getByRole('button', { name: 'Tạm ngưng' }))

    await waitFor(() => {
      expect(statusSpy).toHaveBeenCalledWith(10, false)
    })
    expect(await screen.findByText('Đã tạm ngưng voucher "MOCHI15".')).toBeTruthy()
  })

  it('creates a new voucher from the admin form', async () => {
    vi.spyOn(voucherApi, 'listAdminVouchers').mockResolvedValue([])
    const createSpy = vi.spyOn(voucherApi, 'createVoucher').mockResolvedValue({
      ...SAMPLE_VOUCHER,
      id: 11,
      code: 'TET50K',
      name: 'Giảm 50k đón Tết',
      discountType: 'FIXED',
      discountValue: 50000,
      maxDiscountAmount: null,
    })

    renderPage()

    await screen.findByText('Chưa có phiếu giảm giá nào.')

    fireEvent.change(screen.getByLabelText('Mã giảm giá'), {
      target: { value: 'tet50k' },
    })
    fireEvent.change(screen.getByLabelText('Tên chương trình'), {
      target: { value: 'Giảm 50k đón Tết' },
    })
    fireEvent.change(screen.getByLabelText('Loại giảm giá'), {
      target: { value: 'FIXED' },
    })
    fireEvent.change(screen.getByLabelText(/Giá trị giảm/), {
      target: { value: '50000' },
    })
    fireEvent.change(screen.getByLabelText('Giới hạn lượt'), {
      target: { value: '40' },
    })

    fireEvent.click(screen.getByRole('button', { name: 'Tạo Voucher' }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          code: 'TET50K',
          name: 'Giảm 50k đón Tết',
          voucherScope: 'ORDER',
          discountType: 'FIXED',
          discountValue: 50000,
          maxDiscountAmount: null,
          usageLimit: 40,
          isActive: true,
        }),
      )
    })
    expect(await screen.findByText('Đã tạo voucher "TET50K".')).toBeTruthy()
  })

  it('creates a SHIPPING FREE_SHIP voucher with minOrderAmount', async () => {
    vi.spyOn(voucherApi, 'listAdminVouchers').mockResolvedValue([])
    const createSpy = vi.spyOn(voucherApi, 'createVoucher').mockResolvedValue({
      ...SAMPLE_VOUCHER,
      id: 12,
      code: 'FREESHIP200',
      name: 'Miễn phí vận chuyển đơn từ 200k',
      voucherScope: 'SHIPPING',
      discountType: 'FREE_SHIP',
      discountValue: 0,
      maxDiscountAmount: null,
      minOrderAmount: 200000,
    })

    renderPage()
    await screen.findByText('Chưa có phiếu giảm giá nào.')

    fireEvent.change(screen.getByLabelText('Mã giảm giá'), {
      target: { value: 'freeship200' },
    })
    fireEvent.change(screen.getByLabelText('Tên chương trình'), {
      target: { value: 'Miễn phí vận chuyển đơn từ 200k' },
    })
    fireEvent.change(screen.getByLabelText('Nhóm áp dụng'), {
      target: { value: 'SHIPPING' },
    })
    fireEvent.change(screen.getByLabelText('Loại giảm giá'), {
      target: { value: 'FREE_SHIP' },
    })
    fireEvent.change(screen.getByLabelText('Đơn tối thiểu (đ)'), {
      target: { value: '200000' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Tạo Voucher' }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          code: 'FREESHIP200',
          voucherScope: 'SHIPPING',
          discountType: 'FREE_SHIP',
          discountValue: 0,
          minOrderAmount: 200000,
        }),
      )
    })
    expect(await screen.findByText('Đã tạo voucher "FREESHIP200".')).toBeTruthy()
  })
})
