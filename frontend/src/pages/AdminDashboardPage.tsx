import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowRight,
  BarChart3,
  CalendarRange,
  PackageCheck,
  Scissors,
  ShoppingBag,
  TrendingUp,
  Users,
  Wallet,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { getApiErrorMessage } from '../lib/api'
import { reportApi } from '../lib/reportApi'
import { formatVnd } from '../types/catalog'
import type {
  BookingUtilizationItem,
  RevenueGroupBy,
  RevenuePointResponse,
} from '../types/report'

type DatePreset = '7d' | '30d' | '90d' | 'month'

const PRESET_OPTIONS: { id: DatePreset; label: string }[] = [
  { id: '7d', label: '7 ngày' },
  { id: '30d', label: '30 ngày' },
  { id: '90d', label: '90 ngày' },
  { id: 'month', label: 'Tháng này' },
]

function formatIsoDateLocal(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function getPresetRange(preset: DatePreset): { from: string; to: string } {
  const today = new Date()
  const to = formatIsoDateLocal(today)
  if (preset === 'month') {
    const startOfMonth = new Date(today.getFullYear(), today.getMonth(), 1)
    return { from: formatIsoDateLocal(startOfMonth), to }
  }
  const daysBack = preset === '7d' ? 6 : preset === '30d' ? 29 : 89
  const start = new Date(today)
  start.setDate(today.getDate() - daysBack)
  return { from: formatIsoDateLocal(start), to }
}

function formatCompactVndAxis(value: number): string {
  if (value >= 1_000_000) {
    const millions = value / 1_000_000
    return `${Number.isInteger(millions) ? millions : millions.toFixed(1)}tr`
  }
  if (value >= 1_000) {
    return `${Math.round(value / 1_000)}k`
  }
  return String(value)
}

interface RevenueTooltipEntry {
  name?: string | number
  value?: unknown
  color?: string
  payload?: RevenuePointResponse
}

function RevenueChartTooltip({
  active,
  label,
  payload,
}: {
  active?: boolean
  label?: string | number
  payload?: readonly RevenueTooltipEntry[]
}) {
  if (!active || !payload || payload.length === 0) {
    return null
  }
  const point = payload[0]?.payload
  return (
    <div className="rounded-2xl border border-[#12303A]/12 bg-white p-3 text-xs shadow-lg">
      <p className="font-bold text-[#12303A]">Kỳ: {label}</p>
      <div className="mt-1.5 space-y-1">
        {payload.map((entry) => (
          <div key={String(entry.name)} className="flex items-center justify-between gap-4">
            <span className="flex items-center gap-1.5 text-[#4A636C]">
              <span
                className="inline-block h-2.5 w-2.5 rounded-full"
                style={{ backgroundColor: entry.color || '#0E7C7B' }}
              />
              <span>{entry.name}</span>
            </span>
            <span className="font-bold text-[#12303A]">{formatVnd(Number(entry.value ?? 0))}</span>
          </div>
        ))}
      </div>
      {point && (
        <div className="mt-2 border-t border-[#12303A]/10 pt-1.5">
          <div className="flex items-center justify-between gap-4 font-bold text-[#0E7C7B]">
            <span>Tổng thực thu</span>
            <span>{formatVnd(point.totalRevenue)}</span>
          </div>
          <p className="mt-0.5 text-[11px] text-[#4A636C]">
            {point.transactionCount} giao dịch thành công
          </p>
        </div>
      )}
    </div>
  )
}

interface UtilizationTooltipEntry {
  value?: unknown
  payload?: BookingUtilizationItem
}

function UtilizationChartTooltip({
  active,
  payload,
}: {
  active?: boolean
  payload?: readonly UtilizationTooltipEntry[]
}) {
  if (!active || !payload || payload.length === 0 || !payload[0]?.payload) {
    return null
  }
  const item = payload[0].payload
  return (
    <div className="rounded-2xl border border-[#12303A]/12 bg-white p-3 text-xs shadow-lg">
      <p className="font-bold text-[#12303A]">{item.groomerName}</p>
      <p className="mt-1 text-[#4A636C]">
        Hiệu suất: <strong className="text-[#0E7C7B]">{item.utilizationPercent}%</strong>
      </p>
      <p className="text-[#4A636C]">
        Giờ làm: {item.bookedMinutes} / {item.shiftMinutes} phút
      </p>
      <p className="text-[#4A636C]">
        Lịch hoàn thành: {item.completedCount} / {item.bookingCount}
      </p>
    </div>
  )
}

/**
 * Admin revenue & operations dashboard showing 100% real-time revenue breakdown
 * (orders + Spa 30% deposits + Spa 70% balances), groomer utilization, top products,
 * and low-stock alerts.
 */
export function AdminDashboardPage() {
  const initialRange = useMemo(() => getPresetRange('30d'), [])

  const [activePreset, setActivePreset] = useState<DatePreset | null>('30d')
  const [fromDate, setFromDate] = useState(initialRange.from)
  const [toDate, setToDate] = useState(initialRange.to)
  const [groupBy, setGroupBy] = useState<RevenueGroupBy>('DAY')
  const [lowStockThreshold, setLowStockThreshold] = useState(5)

  const isDateRangeInvalid = Boolean(fromDate && toDate && fromDate > toDate)
  const isQueryEnabled = Boolean(fromDate && toDate && !isDateRangeInvalid)
  const safeThreshold = Number.isFinite(lowStockThreshold) && lowStockThreshold >= 1 ? lowStockThreshold : 5

  const applyPreset = (preset: DatePreset) => {
    const range = getPresetRange(preset)
    setActivePreset(preset)
    setFromDate(range.from)
    setToDate(range.to)
  }

  const summaryQuery = useQuery({
    queryKey: ['admin', 'dashboard', 'summary', { from: fromDate, to: toDate, lowStockThreshold: safeThreshold }],
    queryFn: () =>
      reportApi.getDashboardSummary({
        from: fromDate,
        to: toDate,
        lowStockThreshold: safeThreshold,
      }),
    enabled: isQueryEnabled,
  })

  const revenueQuery = useQuery({
    queryKey: ['admin', 'reports', 'revenue', { from: fromDate, to: toDate, groupBy }],
    queryFn: () =>
      reportApi.getRevenueReport({
        from: fromDate,
        to: toDate,
        groupBy,
      }),
    enabled: isQueryEnabled,
  })

  const topProductsQuery = useQuery({
    queryKey: ['admin', 'reports', 'top-products', { from: fromDate, to: toDate, limit: 8 }],
    queryFn: () =>
      reportApi.getTopProducts({
        from: fromDate,
        to: toDate,
        limit: 8,
      }),
    enabled: isQueryEnabled,
  })

  const utilizationQuery = useQuery({
    queryKey: ['admin', 'reports', 'booking-utilization', { from: fromDate, to: toDate }],
    queryFn: () =>
      reportApi.getBookingUtilization({
        from: fromDate,
        to: toDate,
      }),
    enabled: isQueryEnabled,
  })

  const lowStockQuery = useQuery({
    queryKey: ['admin', 'reports', 'low-stock', { threshold: safeThreshold, page: 0, size: 10 }],
    queryFn: () =>
      reportApi.getLowStock({
        threshold: safeThreshold,
        page: 0,
        size: 10,
      }),
  })

  const summary = summaryQuery.data
  const revenuePoints = revenueQuery.data?.points ?? []
  const topProducts = topProductsQuery.data ?? []
  const utilizationItems = utilizationQuery.data ?? []
  const lowStockItems = lowStockQuery.data?.items ?? []

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <BarChart3 className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Dashboard doanh thu &amp; vận hành</h1>
            <p className="text-sm text-[#4A636C]">
              Số liệu thực 100% từ giao dịch đã thanh toán (Đơn hàng + Cọc Spa 30% + Tất toán Spa 70%).
            </p>
          </div>
        </div>

        <Link
          to="/admin/inventory"
          className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
        >
          <span>Quản lý tồn kho</span>
          <ArrowRight className="h-3.5 w-3.5 text-[var(--color-primary)]" />
        </Link>
      </div>

      {/* Filters */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2">
            <span className="inline-flex items-center gap-1.5 text-xs font-bold text-[#12303A]">
              <CalendarRange className="h-4 w-4 text-[var(--color-primary)]" />
              <span>Khoảng thời gian:</span>
            </span>
            {PRESET_OPTIONS.map((preset) => (
              <button
                key={preset.id}
                type="button"
                onClick={() => applyPreset(preset.id)}
                className={`h-9 rounded-xl px-3.5 text-xs font-semibold transition-colors ${
                  activePreset === preset.id
                    ? 'bg-[var(--color-primary)] text-white'
                    : 'border border-[#12303A]/15 bg-[#FAFCFC] text-[#12303A] hover:bg-[var(--color-surface)]'
                }`}
              >
                {preset.label}
              </button>
            ))}
          </div>

          <div className="inline-flex rounded-xl border border-[#12303A]/15 bg-[#FAFCFC] p-1">
            <button
              type="button"
              onClick={() => setGroupBy('DAY')}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                groupBy === 'DAY'
                  ? 'bg-[var(--color-primary)] text-white'
                  : 'text-[#12303A] hover:bg-white'
              }`}
            >
              Theo ngày
            </button>
            <button
              type="button"
              onClick={() => setGroupBy('MONTH')}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                groupBy === 'MONTH'
                  ? 'bg-[var(--color-primary)] text-white'
                  : 'text-[#12303A] hover:bg-white'
              }`}
            >
              Theo tháng
            </button>
          </div>
        </div>

        <div className="grid gap-3 sm:grid-cols-3">
          <div>
            <label htmlFor="dashboard-from" className="mb-1 block text-xs font-bold text-[#12303A]">
              Từ ngày
            </label>
            <input
              id="dashboard-from"
              type="date"
              value={fromDate}
              onChange={(e) => {
                setActivePreset(null)
                setFromDate(e.target.value)
              }}
              className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A]"
            />
          </div>

          <div>
            <label htmlFor="dashboard-to" className="mb-1 block text-xs font-bold text-[#12303A]">
              Đến ngày
            </label>
            <input
              id="dashboard-to"
              type="date"
              value={toDate}
              onChange={(e) => {
                setActivePreset(null)
                setToDate(e.target.value)
              }}
              className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A]"
            />
          </div>

          <div>
            <label
              htmlFor="dashboard-low-stock-threshold"
              className="mb-1 block text-xs font-bold text-[#12303A]"
            >
              Ngưỡng cảnh báo tồn kho
            </label>
            <input
              id="dashboard-low-stock-threshold"
              type="number"
              min={1}
              max={100}
              value={lowStockThreshold}
              onChange={(e) => {
                const parsed = Number(e.target.value)
                setLowStockThreshold(Number.isFinite(parsed) && parsed >= 1 ? parsed : 5)
              }}
              className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A]"
            />
          </div>
        </div>

        {isDateRangeInvalid && (
          <div
            role="alert"
            className="flex items-center gap-2 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-3.5 text-sm font-medium text-[#9A3412]"
          >
            <AlertTriangle className="h-4 w-4 shrink-0" />
            <span>Ngày bắt đầu không được lớn hơn ngày kết thúc.</span>
          </div>
        )}
      </section>

      {/* Summary Error */}
      {!isDateRangeInvalid && summaryQuery.isError && (
        <div
          role="alert"
          className="flex items-center gap-2 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="h-4 w-4 shrink-0" />
          <span>{getApiErrorMessage(summaryQuery.error, 'Không thể tải tổng quan doanh thu.')}</span>
        </div>
      )}

      {/* 4 KPI Cards */}
      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {/* Card 1: 100% Revenue Breakdown */}
        <article className="rounded-3xl border border-[#0E7C7B]/20 bg-[var(--color-surface-alt)] p-5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold uppercase tracking-wide text-[#0E7C7B]">
              Tổng doanh thu thực (100%)
            </span>
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[var(--color-primary)] text-white">
              <Wallet className="h-4 w-4" />
            </span>
          </div>

          {summaryQuery.isLoading ? (
            <p className="mt-3 text-sm text-[#4A636C]">Đang tải...</p>
          ) : summary ? (
            <>
              <p className="mt-2 text-2xl font-bold text-[#12303A]">
                {formatVnd(summary.totalRevenue)}
              </p>
              <p className="mt-1 text-[11px] text-[#4A636C]">
                100% = Đơn hàng + Cọc Spa + Tất toán Spa (loại trừ giao dịch chờ/thất bại/hoàn tiền)
              </p>
              <dl className="mt-3 space-y-1 border-t border-[#12303A]/10 pt-2.5 text-xs">
                <div className="flex justify-between">
                  <dt className="text-[#4A636C]">Đơn hàng</dt>
                  <dd className="font-bold text-[#12303A]">{formatVnd(summary.orderRevenue)}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-[#4A636C]">Cọc Spa</dt>
                  <dd className="font-bold text-[#12303A]">
                    {formatVnd(summary.bookingDepositRevenue)}
                  </dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-[#4A636C]">Tất toán Spa</dt>
                  <dd className="font-bold text-[#12303A]">
                    {formatVnd(summary.bookingBalanceRevenue)}
                  </dd>
                </div>
              </dl>
              <div className="mt-2.5 flex items-center justify-between rounded-xl bg-[#FFF0EB] px-2.5 py-1.5 text-xs font-semibold text-[#9A3412]">
                <span>Đã hoàn tiền</span>
                <span>{formatVnd(summary.refundedAmount)}</span>
              </div>
            </>
          ) : (
            <p className="mt-3 text-sm text-[#4A636C]">—</p>
          )}
        </article>

        {/* Card 2: Orders */}
        <article className="rounded-3xl border border-[#12303A]/10 bg-white p-5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold uppercase tracking-wide text-[#4A636C]">
              Đơn hàng
            </span>
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[var(--color-surface)] text-[var(--color-primary)]">
              <ShoppingBag className="h-4 w-4" />
            </span>
          </div>

          {summaryQuery.isLoading ? (
            <p className="mt-3 text-sm text-[#4A636C]">Đang tải...</p>
          ) : summary ? (
            <>
              <p className="mt-2 text-2xl font-bold text-[#12303A]">
                {summary.completedOrders} / {summary.totalOrders}
              </p>
              <p className="mt-1 text-xs font-medium text-[#047857]">Đơn hàng hoàn thành</p>
              <p className="mt-3 text-xs text-[#4A636C]">
                Tổng số đơn phát sinh trong kỳ: <strong>{summary.totalOrders}</strong>
              </p>
            </>
          ) : (
            <p className="mt-3 text-sm text-[#4A636C]">—</p>
          )}
        </article>

        {/* Card 3: Spa Bookings */}
        <article className="rounded-3xl border border-[#12303A]/10 bg-white p-5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold uppercase tracking-wide text-[#4A636C]">
              Lịch Spa
            </span>
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[#FFF7E0] text-[#9A6B00]">
              <Scissors className="h-4 w-4" />
            </span>
          </div>

          {summaryQuery.isLoading ? (
            <p className="mt-3 text-sm text-[#4A636C]">Đang tải...</p>
          ) : summary ? (
            <>
              <p className="mt-2 text-2xl font-bold text-[#12303A]">
                {summary.completedBookings} / {summary.totalBookings}
              </p>
              <p className="mt-1 text-xs font-medium text-[#047857]">Lịch Spa hoàn thành</p>
              <p className="mt-3 text-xs text-[#4A636C]">
                Tổng số lịch đặt Spa trong kỳ: <strong>{summary.totalBookings}</strong>
              </p>
            </>
          ) : (
            <p className="mt-3 text-sm text-[#4A636C]">—</p>
          )}
        </article>

        {/* Card 4: Active Customers & Low Stock */}
        <article className="rounded-3xl border border-[#12303A]/10 bg-white p-5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold uppercase tracking-wide text-[#4A636C]">
              Khách hàng &amp; Tồn kho
            </span>
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[#FFF0EB] text-[#9A3412]">
              <Users className="h-4 w-4" />
            </span>
          </div>

          {summaryQuery.isLoading ? (
            <p className="mt-3 text-sm text-[#4A636C]">Đang tải...</p>
          ) : summary ? (
            <div className="mt-2 space-y-3">
              <div>
                <p className="text-2xl font-bold text-[#12303A]">{summary.activeCustomers}</p>
                <p className="text-xs text-[#4A636C]">Khách hàng hoạt động</p>
              </div>
              <div className="flex items-center justify-between rounded-2xl border border-[#FF7A59]/25 bg-[#FFF7F4] px-3 py-2">
                <div>
                  <p className="text-xs font-bold text-[#9A3412]">
                    Cảnh báo tồn kho (&lt;= {safeThreshold})
                  </p>
                  <p className="text-sm font-bold text-[#12303A]">{summary.lowStockCount} SKU</p>
                </div>
                <Link
                  to="/admin/inventory"
                  className="text-xs font-bold text-[var(--color-primary)] hover:underline"
                >
                  Xem kho
                </Link>
              </div>
            </div>
          ) : (
            <p className="mt-3 text-sm text-[#4A636C]">—</p>
          )}
        </article>
      </section>

      {/* Revenue Breakdown Chart */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-[#12303A]">
              Biểu đồ doanh thu theo {groupBy === 'DAY' ? 'ngày' : 'tháng'}
            </h2>
            <p className="text-xs text-[#4A636C]">
              Phân tách nguồn thu thực tế: Đơn hàng, Cọc Spa 30% và Tất toán Spa 70%.
            </p>
          </div>
          {revenueQuery.data && (
            <span className="rounded-full bg-[var(--color-surface)] px-3 py-1 text-xs font-bold text-[#0E7C7B]">
              Tổng kỳ: {formatVnd(revenueQuery.data.totalRevenue)}
            </span>
          )}
        </div>

        {revenueQuery.isLoading ? (
          <div className="rounded-2xl bg-[#FAFCFC] p-10 text-center text-sm text-[#4A636C]">
            Đang tải biểu đồ doanh thu...
          </div>
        ) : revenueQuery.isError ? (
          <div
            role="alert"
            className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm text-[#9A3412]"
          >
            {getApiErrorMessage(revenueQuery.error, 'Không thể tải báo cáo doanh thu.')}
          </div>
        ) : revenuePoints.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] p-10 text-center text-sm text-[#4A636C]">
            Chưa có giao dịch thanh toán thành công nào trong khoảng thời gian này.
          </div>
        ) : (
          <div className="h-80 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={revenuePoints} margin={{ top: 10, right: 16, left: 8, bottom: 4 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5EEF0" />
                <XAxis dataKey="period" tick={{ fontSize: 12, fill: '#4A636C' }} />
                <YAxis
                  tickFormatter={formatCompactVndAxis}
                  tick={{ fontSize: 12, fill: '#4A636C' }}
                />
                <Tooltip content={(props) => <RevenueChartTooltip {...props} />} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Bar
                  dataKey="orderRevenue"
                  name="Đơn hàng"
                  stackId="revenue"
                  fill="#0E7C7B"
                  radius={[0, 0, 0, 0]}
                />
                <Bar
                  dataKey="bookingDepositRevenue"
                  name="Cọc Spa"
                  stackId="revenue"
                  fill="#FFC857"
                  radius={[0, 0, 0, 0]}
                />
                <Bar
                  dataKey="bookingBalanceRevenue"
                  name="Tất toán Spa"
                  stackId="revenue"
                  fill="#FF7A59"
                  radius={[6, 6, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </section>

      {/* Groomer Utilization */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 space-y-5">
        <div>
          <h2 className="text-lg font-bold text-[#12303A]">Hiệu suất lịch Spa theo Groomer</h2>
          <p className="text-xs text-[#4A636C]">
            Tỷ lệ thời gian phục vụ thực tế trên tổng thời lượng ca trực đã phân bổ.
          </p>
        </div>

        {utilizationQuery.isLoading ? (
          <div className="rounded-2xl bg-[#FAFCFC] p-8 text-center text-sm text-[#4A636C]">
            Đang tải dữ liệu hiệu suất Groomer...
          </div>
        ) : utilizationQuery.isError ? (
          <div
            role="alert"
            className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm text-[#9A3412]"
          >
            {getApiErrorMessage(utilizationQuery.error, 'Không thể tải báo cáo hiệu suất Groomer.')}
          </div>
        ) : utilizationItems.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] p-8 text-center text-sm text-[#4A636C]">
            Chưa có dữ liệu ca làm việc hoặc lịch Spa của Groomer trong kỳ này.
          </div>
        ) : (
          <div className="grid gap-6 lg:grid-cols-12">
            <div className="h-72 w-full lg:col-span-6">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={utilizationItems}
                  margin={{ top: 10, right: 16, left: 0, bottom: 4 }}
                >
                  <CartesianGrid strokeDasharray="3 3" stroke="#E5EEF0" />
                  <XAxis dataKey="groomerName" tick={{ fontSize: 12, fill: '#4A636C' }} />
                  <YAxis domain={[0, 100]} unit="%" tick={{ fontSize: 12, fill: '#4A636C' }} />
                  <Tooltip content={(props) => <UtilizationChartTooltip {...props} />} />
                  <Bar
                    dataKey="utilizationPercent"
                    name="Hiệu suất (%)"
                    fill="#0E7C7B"
                    radius={[8, 8, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>

            <div className="overflow-x-auto rounded-2xl border border-[#12303A]/10 lg:col-span-6">
              <table className="min-w-full divide-y divide-[#12303A]/10 text-left text-xs">
                <thead className="bg-[var(--color-surface-alt)] font-bold text-[#12303A]">
                  <tr>
                    <th className="px-4 py-3">Groomer</th>
                    <th className="px-4 py-3">Phút làm / Ca</th>
                    <th className="px-4 py-3">Lịch hoàn thành</th>
                    <th className="px-4 py-3 text-right">Hiệu suất</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#12303A]/8">
                  {utilizationItems.map((g) => (
                    <tr key={g.groomerId}>
                      <td className="px-4 py-3">
                        <div className="font-semibold text-[#12303A]">{g.groomerName}</div>
                        <div className="text-[11px] text-[#4A636C]">{g.groomerEmail}</div>
                      </td>
                      <td className="px-4 py-3 font-mono text-[#12303A]">
                        {g.bookedMinutes} / {g.shiftMinutes}
                      </td>
                      <td className="px-4 py-3 text-[#12303A]">
                        {g.completedCount} / {g.bookingCount}
                      </td>
                      <td className="px-4 py-3 text-right font-bold text-[#0E7C7B]">
                        {g.utilizationPercent}%
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </section>

      {/* Bottom Grid: Top Products & Low Stock Alerts */}
      <div className="grid gap-6 lg:grid-cols-12">
        {/* Top Products */}
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 space-y-4 lg:col-span-7">
          <div className="flex items-center gap-2">
            <TrendingUp className="h-5 w-5 text-[var(--color-primary)]" />
            <div>
              <h2 className="text-lg font-bold text-[#12303A]">Sản phẩm bán chạy</h2>
              <p className="text-xs text-[#4A636C]">
                Xếp hạng theo doanh thu gộp từ các đơn hàng đã thanh toán.
              </p>
            </div>
          </div>

          {topProductsQuery.isLoading ? (
            <div className="rounded-2xl bg-[#FAFCFC] p-8 text-center text-sm text-[#4A636C]">
              Đang tải top sản phẩm...
            </div>
          ) : topProductsQuery.isError ? (
            <div
              role="alert"
              className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm text-[#9A3412]"
            >
              {getApiErrorMessage(topProductsQuery.error, 'Không thể tải danh sách sản phẩm bán chạy.')}
            </div>
          ) : topProducts.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] p-8 text-center text-sm text-[#4A636C]">
              Chưa có sản phẩm nào phát sinh doanh số trong kỳ này.
            </div>
          ) : (
            <div className="overflow-x-auto rounded-2xl border border-[#12303A]/10">
              <table className="min-w-full divide-y divide-[#12303A]/10 text-left text-xs">
                <thead className="bg-[var(--color-surface-alt)] font-bold text-[#12303A]">
                  <tr>
                    <th className="px-3.5 py-3">#</th>
                    <th className="px-3.5 py-3">Sản phẩm &amp; Biến thể</th>
                    <th className="px-3.5 py-3">SKU</th>
                    <th className="px-3.5 py-3 text-right">Đã bán</th>
                    <th className="px-3.5 py-3 text-right">Doanh thu</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#12303A]/8">
                  {topProducts.map((item, idx) => (
                    <tr key={item.variantId} className="hover:bg-[#FAFCFC]">
                      <td className="px-3.5 py-3 font-bold text-[#0E7C7B]">{idx + 1}</td>
                      <td className="px-3.5 py-3">
                        <div className="font-semibold text-[#12303A]">{item.productName}</div>
                        <div className="text-[11px] text-[#4A636C]">{item.variantName}</div>
                      </td>
                      <td className="px-3.5 py-3 font-mono text-[#4A636C]">{item.sku}</td>
                      <td className="px-3.5 py-3 text-right font-semibold text-[#12303A]">
                        {item.unitsSold}
                      </td>
                      <td className="px-3.5 py-3 text-right font-bold text-[#12303A]">
                        {formatVnd(item.grossRevenue)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        {/* Low Stock Alerts Widget */}
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 space-y-4 lg:col-span-5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <PackageCheck className="h-5 w-5 text-[var(--color-accent)]" />
              <div>
                <h2 className="text-lg font-bold text-[#12303A]">Cảnh báo sắp hết hàng</h2>
                <p className="text-xs text-[#4A636C]">
                  SKU có tồn kho &lt;= {safeThreshold} sản phẩm
                </p>
              </div>
            </div>
            <Link
              to="/admin/inventory"
              className="text-xs font-bold text-[var(--color-primary)] hover:underline"
            >
              Nhập kho →
            </Link>
          </div>

          {lowStockQuery.isLoading ? (
            <div className="rounded-2xl bg-[#FAFCFC] p-8 text-center text-sm text-[#4A636C]">
              Đang kiểm tra tồn kho...
            </div>
          ) : lowStockQuery.isError ? (
            <div
              role="alert"
              className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm text-[#9A3412]"
            >
              {getApiErrorMessage(lowStockQuery.error, 'Không thể tải danh sách sắp hết hàng.')}
            </div>
          ) : lowStockItems.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] p-8 text-center text-sm text-[#4A636C]">
              Không có SKU nào dưới ngưỡng {safeThreshold}.
            </div>
          ) : (
            <ul className="space-y-2.5">
              {lowStockItems.map((item) => (
                <li
                  key={item.variantId}
                  className="flex items-center justify-between gap-3 rounded-2xl border border-[#FF7A59]/25 bg-[#FFF7F4] px-3.5 py-2.5 text-xs"
                >
                  <div className="min-w-0">
                    <p className="truncate font-bold text-[#12303A]">{item.productName}</p>
                    <p className="truncate text-[#4A636C]">
                      {item.variantName} · <span className="font-mono">{item.sku}</span> ·{' '}
                      {formatVnd(item.price)}
                    </p>
                  </div>
                  <span className="shrink-0 rounded-full bg-[#FFF0EB] px-2.5 py-1 font-bold text-[#9A3412]">
                    Còn {item.stockQty}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  )
}
