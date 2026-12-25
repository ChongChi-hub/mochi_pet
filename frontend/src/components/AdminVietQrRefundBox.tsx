import { useState } from 'react'
import { AlertTriangle, Check, CheckCircle2, Copy, QrCode } from 'lucide-react'
import { buildVietQrImageUrl } from '../lib/vietqr'
import { formatVnd } from '../types/catalog'
import { formatDateTimeVi, type PaymentStatus, type RefundBankInfo } from '../types/commerce'

export interface AdminVietQrRefundBoxProps {
  paymentStatus: PaymentStatus | null | undefined
  refundBankInfo?: RefundBankInfo | null
  refundedAt?: string | null
  amount: number
  referenceCode: string
}

/**
 * Displays customer refund bank destination details and a VietQR code for Admin manual refund transfers.
 */
export function AdminVietQrRefundBox({
  paymentStatus,
  refundBankInfo,
  refundedAt,
  amount,
  referenceCode,
}: AdminVietQrRefundBoxProps) {
  const [copied, setCopied] = useState(false)

  if (paymentStatus !== 'REFUND_PENDING' && paymentStatus !== 'REFUNDED') {
    return null
  }

  const transferNote = `HOAN TIEN ${referenceCode}`

  const handleCopyAccount = async () => {
    if (!refundBankInfo?.accountNumber) return
    try {
      await navigator.clipboard?.writeText(refundBankInfo.accountNumber)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    } catch {
      setCopied(false)
    }
  }

  if (paymentStatus === 'REFUNDED') {
    return (
      <div className="rounded-2xl border border-[#047857]/25 bg-[#ECFDF5] p-4 space-y-2.5 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2 font-bold text-[#047857]">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>Đã hoàn tiền thủ công</span>
          </div>
          {refundedAt && (
            <span className="font-semibold text-[#047857]">
              Hoàn lúc: {formatDateTimeVi(refundedAt)}
            </span>
          )}
        </div>

        <div className="grid gap-1.5 rounded-xl border border-[#047857]/15 bg-white p-3 text-[#12303A] sm:grid-cols-2">
          <div>
            <span className="text-[#4A636C]">Số tiền hoàn: </span>
            <strong className="text-[#047857]">{formatVnd(amount)}</strong>
          </div>
          <div>
            <span className="text-[#4A636C]">Nội dung CK: </span>
            <strong className="font-mono">{transferNote}</strong>
          </div>
          {refundBankInfo ? (
            <>
              <div>
                <span className="text-[#4A636C]">Ngân hàng: </span>
                <strong>
                  {refundBankInfo.bankName} ({refundBankInfo.bankCode})
                </strong>
              </div>
              <div>
                <span className="text-[#4A636C]">Số tài khoản: </span>
                <strong className="font-mono">{refundBankInfo.accountNumber}</strong>
              </div>
              <div className="sm:col-span-2">
                <span className="text-[#4A636C]">Tên chủ tài khoản: </span>
                <strong>{refundBankInfo.accountName}</strong>
              </div>
            </>
          ) : (
            <div className="sm:col-span-2 text-[#4A636C]">
              Không có thông tin tài khoản nhận hoàn tiền lưu kèm.
            </div>
          )}
        </div>
      </div>
    )
  }

  // REFUND_PENDING
  if (!refundBankInfo) {
    return (
      <div
        role="alert"
        className="rounded-2xl border border-[#F59E0B]/40 bg-[#FFF7E0] p-4 space-y-2 text-xs text-[#78350F]"
      >
        <div className="flex items-start gap-2 font-bold">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>
            Khách hàng chưa cung cấp thông tin tài khoản ngân hàng nhận hoàn tiền. Vui lòng liên hệ
            hoặc chờ khách hàng cập nhật STK trên trang chi tiết để hiển thị mã VietQR.
          </span>
        </div>
        <div className="flex flex-wrap gap-4 pl-6 text-[#12303A]">
          <span>
            Số tiền hoàn: <strong>{formatVnd(amount)}</strong>
          </span>
          <span>
            Nội dung CK: <strong className="font-mono">{transferNote}</strong>
          </span>
        </div>
      </div>
    )
  }

  const qrImageUrl = buildVietQrImageUrl({
    bankCode: refundBankInfo.bankCode,
    accountNumber: refundBankInfo.accountNumber,
    accountName: refundBankInfo.accountName,
    amount,
    addInfo: transferNote,
  })

  return (
    <div className="rounded-2xl border border-[var(--color-primary)]/30 bg-white p-4 space-y-3 text-xs">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2 font-bold text-[#12303A]">
          <QrCode className="h-4 w-4 text-[var(--color-primary)]" />
          <span>Mã VietQR hoàn tiền thủ công</span>
        </div>
        <span className="rounded-full bg-[#FFF7E0] px-2.5 py-0.5 text-[11px] font-bold text-[#78350F]">
          Chờ hoàn tiền thủ công
        </span>
      </div>

      <div className="flex flex-col gap-4 sm:flex-row sm:items-start">
        <div className="shrink-0 self-center rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-2 sm:self-start">
          <img
            src={qrImageUrl}
            alt={`Mã VietQR hoàn tiền cho ${refundBankInfo.accountName}`}
            width={176}
            height={208}
            loading="lazy"
            decoding="async"
            className="h-52 w-44 rounded-xl object-contain"
          />
        </div>

        <div className="flex-1 space-y-2.5">
          <dl className="space-y-1.5 rounded-xl bg-[#FAFCFC] p-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <dt className="text-[#4A636C]">Ngân hàng</dt>
              <dd className="font-bold text-[#12303A]">
                {refundBankInfo.bankName} ({refundBankInfo.bankCode})
              </dd>
            </div>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <dt className="text-[#4A636C]">Số tài khoản</dt>
              <dd className="flex items-center gap-2 font-mono font-bold text-[#12303A]">
                <span>{refundBankInfo.accountNumber}</span>
                <button
                  type="button"
                  onClick={handleCopyAccount}
                  className="inline-flex items-center gap-1 rounded-lg border border-[#12303A]/15 bg-white px-2 py-0.5 font-sans text-[11px] font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  {copied ? (
                    <>
                      <Check className="h-3 w-3 text-[#047857]" />
                      <span>Đã sao chép</span>
                    </>
                  ) : (
                    <>
                      <Copy className="h-3 w-3" />
                      <span>Sao chép STK</span>
                    </>
                  )}
                </button>
              </dd>
            </div>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <dt className="text-[#4A636C]">Tên chủ tài khoản</dt>
              <dd className="font-bold text-[#12303A]">{refundBankInfo.accountName}</dd>
            </div>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <dt className="text-[#4A636C]">Số tiền hoàn</dt>
              <dd className="text-sm font-bold text-[var(--color-primary)]">
                {formatVnd(amount)}
              </dd>
            </div>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <dt className="text-[#4A636C]">Nội dung CK</dt>
              <dd className="font-mono font-bold text-[#12303A]">{transferNote}</dd>
            </div>
          </dl>

          <p className="rounded-xl border border-[var(--color-primary)]/20 bg-[var(--color-surface)] p-3 leading-relaxed text-[#12303A]">
            <strong>Hướng dẫn Admin:</strong> Dùng ứng dụng ngân hàng quét mã VietQR bên cạnh, kiểm
            tra đúng tên chủ tài khoản &amp; số tiền <strong>{formatVnd(amount)}</strong> rồi chuyển
            khoản. Sau khi chuyển khoản thành công, bấm nút{' '}
            <strong>Xác nhận đã hoàn tiền</strong> bên dưới.
          </p>
        </div>
      </div>
    </div>
  )
}
