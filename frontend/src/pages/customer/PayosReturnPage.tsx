import { Link, useLocation } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  AlertTriangle,
  CalendarCheck2,
  CheckCircle2,
  Clock3,
  Info,
  PackageCheck,
  XCircle,
} from 'lucide-react'
import { paymentApi } from '../../lib/paymentApi'
import { useDocumentMeta } from '../../lib/seo'
import { formatVnd } from '../../types/catalog'
import { getCommerceErrorMessage, type PayosReturnResponse } from '../../types/commerce'

const PAYOS_STATUS_LABELS: Record<string, string> = {
  PAID: 'Đã thanh toán',
  CANCELLED: 'Đã hủy',
  EXPIRED: 'Hết hạn',
  PENDING: 'Đang chờ thanh toán',
  NOT_FOUND: 'Không tìm thấy',
}

function getPayosHeading(data: PayosReturnResponse): string {
  if (!data.verified || data.status === 'NOT_FOUND') {
    return 'Không tìm thấy giao dịch PayOS'
  }
  if (data.success && data.status === 'PAID') {
    return 'Thanh toán PayOS hoàn tất'
  }
  if (data.status === 'EXPIRED') {
    return 'Giao dịch PayOS đã hết hạn'
  }
  if (data.status === 'CANCELLED') {
    return 'Giao dịch PayOS đã bị hủy'
  }
  if (data.status === 'PENDING') {
    return 'Giao dịch PayOS đang chờ xử lý'
  }
  return 'Giao dịch PayOS chưa hoàn tất'
}

function getPayosDescription(data: PayosReturnResponse): string {
  if (!data.verified || data.status === 'NOT_FOUND') {
    return 'Không tìm thấy thông tin giao dịch hoặc không thể xác thực trạng thái thanh toán từ PayOS.'
  }
  if (data.success && data.status === 'PAID') {
    return 'Giao dịch VietQR đã được xác thực thành công với PayOS và đồng bộ vào hệ thống Mochi Pet.'
  }
  if (data.status === 'EXPIRED') {
    return 'Liên kết thanh toán VietQR đã hết hạn. Bạn có thể tạo lại liên kết thanh toán trong chi tiết đơn hàng hoặc lịch hẹn.'
  }
  if (data.status === 'CANCELLED') {
    return 'Giao dịch thanh toán qua PayOS đã bị hủy. Bạn có thể thực hiện thanh toán lại bất cứ lúc nào nếu đơn hoặc lịch hẹn còn hiệu lực.'
  }
  if (data.status === 'PENDING') {
    return 'Hệ thống đang chờ PayOS xác nhận thanh toán VietQR. Trạng thái sẽ tự động cập nhật ngay khi giao dịch hoàn tất.'
  }
  return 'Giao dịch chưa được ghi nhận thành công tại cổng thanh toán PayOS.'
}

export function PayosReturnPage() {
  const { search } = useLocation()

  useDocumentMeta({
    title: 'Kết quả thanh toán PayOS — Mochi Pet',
    description: 'Xác thực trạng thái giao dịch VietQR PayOS tại Mochi Pet.',
    robots: 'index, follow',
    canonicalPath: '/payment/payos-return',
  })

  const verifyQuery = useQuery({
    queryKey: ['payments', 'payos', 'return', search],
    queryFn: () => paymentApi.verifyPayosReturn(search),
  })

  if (verifyQuery.isLoading) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang xác thực kết quả thanh toán từ PayOS...
        </div>
      </div>
    )
  }

  if (verifyQuery.isError || !verifyQuery.data) {
    return (
      <div className="mx-auto max-w-3xl space-y-5 px-4 py-14 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>
            {getCommerceErrorMessage(
              verifyQuery.error,
              'Không thể xác minh dữ liệu trả về từ PayOS.',
            )}
          </span>
        </div>
        <Link
          to="/orders"
          className="inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
        >
          Xem đơn hàng của tôi
        </Link>
      </div>
    )
  }

  const data = verifyQuery.data
  const normalizedStatus = data.status?.toUpperCase() ?? 'NOT_FOUND'
  const isPaidSuccess = data.verified && data.success && normalizedStatus === 'PAID'
  const isPending = data.verified && !data.success && normalizedStatus === 'PENDING'
  const isBookingReturn = Boolean(data.bookingCode && !data.orderCode)
  const statusLabel = PAYOS_STATUS_LABELS[normalizedStatus] ?? normalizedStatus

  return (
    <div className="mx-auto max-w-3xl space-y-6 px-4 py-12 sm:px-6 lg:px-8">
      <div className="rounded-3xl border border-[#12303A]/10 bg-white p-8 shadow-xs space-y-6">
        <div className="flex items-start gap-4">
          <div
            className={`flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl ${
              isPaidSuccess
                ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                : isPending
                  ? 'bg-[#FFF7E0] text-[#78350F]'
                  : 'bg-[#FFF0EB] text-[#9A3412]'
            }`}
          >
            {isPaidSuccess ? (
              <CheckCircle2 className="h-7 w-7" />
            ) : isPending ? (
              <Clock3 className="h-7 w-7" />
            ) : (
              <XCircle className="h-7 w-7" />
            )}
          </div>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">{getPayosHeading(data)}</h1>
            <p className="mt-1 text-sm text-[#4A636C]">{getPayosDescription(data)}</p>
          </div>
        </div>

        <div className="grid gap-3 rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-4 text-sm sm:grid-cols-2">
          <div>
            <span className="text-xs text-[#4A636C]">
              {isBookingReturn ? 'Mã lịch hẹn' : 'Mã đơn hàng'}
            </span>
            <p className="font-mono font-bold text-[#12303A]">
              {isBookingReturn ? data.bookingCode : (data.orderCode ?? data.bookingCode ?? '—')}
            </p>
          </div>
          <div>
            <span className="text-xs text-[#4A636C]">Mã giao dịch PayOS</span>
            <p className="font-mono font-bold text-[#12303A]">{data.txnRef ?? '—'}</p>
          </div>
          <div>
            <span className="text-xs text-[#4A636C]">Số tiền</span>
            <p className="font-bold text-[var(--color-primary)]">
              {data.amount != null ? formatVnd(data.amount) : '—'}
            </p>
          </div>
          <div>
            <span className="text-xs text-[#4A636C]">Trạng thái PayOS</span>
            <p className="font-semibold text-[#12303A]">{statusLabel}</p>
          </div>
        </div>

        <div
          role="note"
          className="flex items-start gap-2.5 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface-alt)] p-4 text-xs leading-relaxed text-[#12303A]"
        >
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
          <span>
            <strong>Đồng bộ trực tiếp với PayOS:</strong> Máy chủ Mochi Pet đã đối chiếu trực tiếp
            trạng thái đơn thanh toán từ API PayOS và tự động đồng bộ song song qua{' '}
            <strong>Webhook PayOS</strong>.
          </span>
        </div>

        <div className="flex flex-wrap gap-3">
          {data.orderCode && (
            <Link
              to={`/orders/${data.orderCode}`}
              className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
            >
              <PackageCheck className="h-4 w-4" />
              <span>Xem chi tiết đơn hàng</span>
            </Link>
          )}
          {data.bookingCode && (
            <Link
              to={`/bookings/${data.bookingCode}`}
              className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
            >
              <CalendarCheck2 className="h-4 w-4" />
              <span>Xem chi tiết lịch hẹn</span>
            </Link>
          )}
          {isBookingReturn ? (
            <Link
              to="/bookings"
              className="inline-flex h-10 items-center rounded-xl border border-[#12303A]/15 bg-white px-5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
            >
              Danh sách lịch Spa
            </Link>
          ) : (
            <Link
              to="/orders"
              className="inline-flex h-10 items-center rounded-xl border border-[#12303A]/15 bg-white px-5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
            >
              Danh sách đơn hàng
            </Link>
          )}
        </div>
      </div>
    </div>
  )
}
