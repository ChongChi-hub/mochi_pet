import { Link, useLocation } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, CalendarCheck2, CheckCircle2, Info, PackageCheck, XCircle } from 'lucide-react'
import { paymentApi } from '../lib/paymentApi'
import { formatVnd } from '../types/catalog'
import { getCommerceErrorMessage, type VnpayReturnResponse } from '../types/commerce'

function getVnpayStatusDescription(data: VnpayReturnResponse): string {
  if (!data.verified) {
    return 'Không thể xác thực chữ ký phản hồi từ VNPay.'
  }
  if (data.success) {
    return 'Chữ ký giao dịch hợp lệ. Hệ thống đang đối chiếu kết quả cuối cùng qua IPN từ VNPay.'
  }
  return `Giao dịch chưa hoàn tất hoặc đã bị hủy tại cổng VNPay (mã: ${data.responseCode ?? 'không xác định'}).`
}

export function VnpayReturnPage() {
  const { search } = useLocation()

  const verifyQuery = useQuery({
    queryKey: ['payments', 'vnpay', 'return', search],
    queryFn: () => paymentApi.verifyVnpayReturn(search),
  })

  if (verifyQuery.isLoading) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang kiểm tra chữ ký kết quả trả về từ VNPay...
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
              'Không thể xác minh dữ liệu trả về từ VNPay.',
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
  const isPaidSuccess = data.verified && data.success
  const isBookingReturn = Boolean(data.bookingCode && !data.orderCode)

  return (
    <div className="mx-auto max-w-3xl space-y-6 px-4 py-12 sm:px-6 lg:px-8">
      <div className="rounded-3xl border border-[#12303A]/10 bg-white p-8 shadow-xs space-y-6">
        <div className="flex items-start gap-4">
          <div
            className={`flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl ${
              isPaidSuccess
                ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                : 'bg-[#FFF0EB] text-[#9A3412]'
            }`}
          >
            {isPaidSuccess ? (
              <CheckCircle2 className="h-7 w-7" />
            ) : (
              <XCircle className="h-7 w-7" />
            )}
          </div>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">
              {isPaidSuccess
                ? 'Giao dịch VNPay hoàn tất'
                : data.verified
                  ? 'Giao dịch VNPay chưa thành công'
                  : 'Chữ ký VNPay không hợp lệ'}
            </h1>
            <p className="mt-1 text-sm text-[#4A636C]">{getVnpayStatusDescription(data)}</p>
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
            <span className="text-xs text-[#4A636C]">Mã tham chiếu giao dịch</span>
            <p className="font-mono font-bold text-[#12303A]">{data.txnRef ?? '—'}</p>
          </div>
          <div>
            <span className="text-xs text-[#4A636C]">Số tiền</span>
            <p className="font-bold text-[var(--color-primary)]">
              {data.amount != null ? formatVnd(data.amount) : '—'}
            </p>
          </div>
          <div>
            <span className="text-xs text-[#4A636C]">Mã phản hồi VNPay</span>
            <p className="font-mono font-semibold text-[#12303A]">{data.responseCode ?? '—'}</p>
          </div>
        </div>

        {/* Display-only IPN notice */}
        <div
          role="note"
          className="flex items-start gap-2.5 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface-alt)] p-4 text-xs leading-relaxed text-[#12303A]"
        >
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
          <span>
            <strong>Lưu ý chỉ hiển thị (Display-only):</strong> Kết quả trên trang này chỉ dùng để
            hiển thị phản hồi từ trình duyệt. Trạng thái thanh toán chính thức được máy chủ Mochi
            Pet cập nhật tự động qua thông báo <strong>IPN</strong> từ VNPay.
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
