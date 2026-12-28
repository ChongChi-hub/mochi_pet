import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { reportApi } from '../../lib/reportApi'
import type {
  BookingUtilizationItem,
  DashboardSummaryResponse,
  LowStockReportItem,
  RevenueReportResponse,
  TopProductReportItem,
} from '../../types/report'
import { AdminDashboardPage } from './AdminDashboardPage'

class ResizeObserverStub {
  observe() {}
  unobserve() {}
  disconnect() {}
}

globalThis.ResizeObserver = ResizeObserverStub as unknown as typeof ResizeObserver

const SAMPLE_SUMMARY: DashboardSummaryResponse = {
  from: '2026-12-01',
  to: '2026-12-21',
  totalRevenue: 15_500_000,
  orderRevenue: 10_000_000,
  bookingDepositRevenue: 1_500_000,
  bookingBalanceRevenue: 4_000_000,
  refundedAmount: 350_000,
  totalOrders: 24,
  completedOrders: 18,
  totalBookings: 15,
  completedBookings: 12,
  activeCustomers: 42,
  lowStockCount: 3,
}

const SAMPLE_REVENUE: RevenueReportResponse = {
  from: '2026-12-01',
  to: '2026-12-21',
  groupBy: 'DAY',
  totalRevenue: 15_500_000,
  points: [
    {
      period: '2026-12-20',
      totalRevenue: 8_000_000,
      orderRevenue: 5_000_000,
      bookingDepositRevenue: 900_000,
      bookingBalanceRevenue: 2_100_000,
      transactionCount: 10,
    },
    {
      period: '2026-12-21',
      totalRevenue: 7_500_000,
      orderRevenue: 5_000_000,
      bookingDepositRevenue: 600_000,
      bookingBalanceRevenue: 1_900_000,
      transactionCount: 9,
    },
  ],
}

const SAMPLE_TOP_PRODUCTS: TopProductReportItem[] = [
  {
    productId: 10,
    variantId: 101,
    productName: 'Hạt Royal Canin Poodle',
    variantName: 'Túi 1.5kg',
    sku: 'RC-PDL-15',
    unitsSold: 14,
    grossRevenue: 4_900_000,
  },
]

const SAMPLE_UTILIZATION: BookingUtilizationItem[] = [
  {
    groomerId: 7,
    groomerName: 'Trần Lan Anh',
    groomerEmail: 'lananh@mochipet.vn',
    bookedMinutes: 360,
    shiftMinutes: 480,
    bookingCount: 6,
    completedCount: 5,
    utilizationPercent: 75,
  },
]

const SAMPLE_LOW_STOCK: LowStockReportItem[] = [
  {
    variantId: 301,
    productId: 30,
    productName: 'Sữa tắm SOS Dịu Nhẹ',
    productSlug: 'sua-tam-sos',
    variantName: 'Chai 530ml',
    sku: 'SOS-530ML',
    stockQty: 2,
    price: 165_000,
    productStatus: 'ACTIVE',
  },
]

function renderAdminDashboard() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminDashboardPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminDashboardPage', () => {
  beforeEach(() => {
    vi.spyOn(reportApi, 'getDashboardSummary').mockResolvedValue(SAMPLE_SUMMARY)
    vi.spyOn(reportApi, 'getRevenueReport').mockResolvedValue(SAMPLE_REVENUE)
    vi.spyOn(reportApi, 'getTopProducts').mockResolvedValue(SAMPLE_TOP_PRODUCTS)
    vi.spyOn(reportApi, 'getBookingUtilization').mockResolvedValue(SAMPLE_UTILIZATION)
    vi.spyOn(reportApi, 'getLowStock').mockResolvedValue({
      items: SAMPLE_LOW_STOCK,
      meta: { page: 0, size: 10, total: 1 },
    })
  })

  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders KPI cards with 100% revenue breakdown, refundedAmount, top products, groomer utilization, and low stock alerts', async () => {
    renderAdminDashboard()

    expect(await screen.findByText('15.500.000 ₫')).toBeTruthy()
    expect(screen.getByText('10.000.000 ₫')).toBeTruthy()
    expect(screen.getByText('1.500.000 ₫')).toBeTruthy()
    expect(screen.getByText('4.000.000 ₫')).toBeTruthy()
    expect(screen.getByText('350.000 ₫')).toBeTruthy()
    expect(screen.getByText('18 / 24')).toBeTruthy()
    expect(screen.getByText('12 / 15')).toBeTruthy()
    expect(screen.getByText('42')).toBeTruthy()
    expect(screen.getByText('3 SKU')).toBeTruthy()

    expect(screen.getByText('Hạt Royal Canin Poodle')).toBeTruthy()
    expect(screen.getByText('RC-PDL-15')).toBeTruthy()
    expect(screen.getByText('Trần Lan Anh')).toBeTruthy()
    expect(screen.getByText('75%')).toBeTruthy()
    expect(screen.getByText('Sữa tắm SOS Dịu Nhẹ')).toBeTruthy()
    expect(screen.getByText('Còn 2')).toBeTruthy()
  })

  it('re-fetches getRevenueReport with groupBy=MONTH when clicking "Theo tháng"', async () => {
    const revenueSpy = vi.spyOn(reportApi, 'getRevenueReport').mockResolvedValue(SAMPLE_REVENUE)

    renderAdminDashboard()
    await screen.findByText('15.500.000 ₫')

    fireEvent.click(screen.getByRole('button', { name: 'Theo tháng' }))

    await waitFor(() => {
      expect(revenueSpy).toHaveBeenLastCalledWith(
        expect.objectContaining({
          groupBy: 'MONTH',
        }),
      )
    })
  })

  it('shows inline validation alert when from > to and avoids firing invalid queries', async () => {
    const summarySpy = vi.spyOn(reportApi, 'getDashboardSummary').mockResolvedValue(SAMPLE_SUMMARY)
    const revenueSpy = vi.spyOn(reportApi, 'getRevenueReport').mockResolvedValue(SAMPLE_REVENUE)

    renderAdminDashboard()
    await screen.findByText('15.500.000 ₫')

    const initialSummaryCalls = summarySpy.mock.calls.length
    const initialRevenueCalls = revenueSpy.mock.calls.length

    const today = new Date()
    const later = new Date(today)
    later.setDate(today.getDate() + 5)
    const earlier = new Date(today)
    earlier.setDate(today.getDate() - 15)
    const toIsoLocal = (d: Date) =>
      `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: toIsoLocal(later) } })
    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: toIsoLocal(earlier) } })

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toContain('Ngày bắt đầu không được lớn hơn ngày kết thúc.')

    expect(summarySpy).toHaveBeenCalledTimes(initialSummaryCalls)
    expect(revenueSpy).toHaveBeenCalledTimes(initialRevenueCalls)
  })

  it('renders empty and error states cleanly', async () => {
    vi.spyOn(reportApi, 'getDashboardSummary').mockRejectedValueOnce(
      new Error('Lỗi tải dữ liệu tổng quan'),
    )
    vi.spyOn(reportApi, 'getRevenueReport').mockResolvedValueOnce({
      ...SAMPLE_REVENUE,
      totalRevenue: 0,
      points: [],
    })
    vi.spyOn(reportApi, 'getTopProducts').mockResolvedValueOnce([])
    vi.spyOn(reportApi, 'getBookingUtilization').mockResolvedValueOnce([])
    vi.spyOn(reportApi, 'getLowStock').mockResolvedValueOnce({
      items: [],
      meta: { page: 0, size: 10, total: 0 },
    })

    renderAdminDashboard()

    const alert = await screen.findByRole('alert')
    expect(alert.textContent).toContain('Lỗi tải dữ liệu tổng quan')

    expect(
      await screen.findByText(/Chưa có giao dịch thanh toán thành công nào trong khoảng thời gian này/i),
    ).toBeTruthy()
    expect(
      screen.getByText(/Chưa có dữ liệu ca làm việc hoặc lịch Spa của Groomer trong kỳ này/i),
    ).toBeTruthy()
    expect(
      screen.getByText(/Chưa có sản phẩm nào phát sinh doanh số trong kỳ này/i),
    ).toBeTruthy()
    expect(screen.getByText(/Không có SKU nào dưới ngưỡng 5/i)).toBeTruthy()
  })
})
