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
import { formatVnd } from '../types/catalog'
import type { BookingUtilizationItem, RevenuePointResponse } from '../types/report'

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
                style={{ backgroundColor: entry.color || '#0B6B6A' }}
              />
              <span>{entry.name}</span>
            </span>
            <span className="font-bold text-[#12303A]">{formatVnd(Number(entry.value ?? 0))}</span>
          </div>
        ))}
      </div>
      {point && (
        <div className="mt-2 border-t border-[#12303A]/10 pt-1.5">
          <div className="flex items-center justify-between gap-4 font-bold text-[#0B6B6A]">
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
        Hiệu suất: <strong className="text-[#0B6B6A]">{item.utilizationPercent}%</strong>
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

/** Stacked bar chart breaking down paid revenue across orders, Spa deposits, and Spa balances. */
export function RevenueBreakdownChart({ data }: { data: RevenuePointResponse[] }) {
  return (
    <div className="h-80 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 16, left: 8, bottom: 4 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E5EEF0" />
          <XAxis dataKey="period" tick={{ fontSize: 12, fill: '#4A636C' }} />
          <YAxis tickFormatter={formatCompactVndAxis} tick={{ fontSize: 12, fill: '#4A636C' }} />
          <Tooltip content={(props) => <RevenueChartTooltip {...props} />} />
          <Legend wrapperStyle={{ fontSize: '12px' }} />
          <Bar
            dataKey="orderRevenue"
            name="Đơn hàng"
            stackId="revenue"
            fill="#0B6B6A"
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
  )
}

/** Bar chart displaying Spa shift utilization percentage per groomer. */
export function GroomerUtilizationChart({ data }: { data: BookingUtilizationItem[] }) {
  return (
    <div className="h-72 w-full lg:col-span-6">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 16, left: 0, bottom: 4 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E5EEF0" />
          <XAxis dataKey="groomerName" tick={{ fontSize: 12, fill: '#4A636C' }} />
          <YAxis domain={[0, 100]} unit="%" tick={{ fontSize: 12, fill: '#4A636C' }} />
          <Tooltip content={(props) => <UtilizationChartTooltip {...props} />} />
          <Bar
            dataKey="utilizationPercent"
            name="Hiệu suất (%)"
            fill="#0B6B6A"
            radius={[8, 8, 0, 0]}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
