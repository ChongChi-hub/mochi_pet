import { useEffect, useId, useState, type FormEvent } from 'react'
import { AlertTriangle, Landmark } from 'lucide-react'
import { VIETQR_BANKS } from '../lib/vietqr'
import type { RefundBankInfo, RefundBankInfoRequest } from '../types/commerce'

const ACCOUNT_NUMBER_REGEX = /^[0-9A-Za-z]{4,32}$/

export interface RefundBankFormProps {
  initialValue?: RefundBankInfo | null
  onSubmit: (payload: RefundBankInfoRequest) => void | Promise<void>
  onCancel?: () => void
  isSubmitting?: boolean
  submitLabel?: string
  cancelLabel?: string
  errorMessage?: string | null
  title?: string
  description?: string
}

/**
 * Accessible Vietnamese bank account form for customer manual refund destination details.
 */
export function RefundBankForm({
  initialValue,
  onSubmit,
  onCancel,
  isSubmitting = false,
  submitLabel = 'Lưu tài khoản nhận hoàn tiền',
  cancelLabel = 'Hủy',
  errorMessage,
  title = 'Thông tin tài khoản nhận hoàn tiền',
  description = 'Quản trị viên sẽ quét mã VietQR theo thông tin bên dưới để chuyển khoản hoàn tiền cho bạn.',
}: RefundBankFormProps) {
  const bankSelectId = useId()
  const accountNumberId = useId()
  const accountNameId = useId()

  const [bankCode, setBankCode] = useState(initialValue?.bankCode ?? '')
  const [accountNumber, setAccountNumber] = useState(initialValue?.accountNumber ?? '')
  const [accountName, setAccountName] = useState(initialValue?.accountName ?? '')
  const [validationError, setValidationError] = useState<string | null>(null)

  const initialBankCode = initialValue?.bankCode ?? ''
  const initialBankName = initialValue?.bankName ?? ''
  const initialAccountNumber = initialValue?.accountNumber ?? ''
  const initialAccountName = initialValue?.accountName ?? ''

  useEffect(() => {
    if (initialAccountNumber || initialBankCode || initialAccountName) {
      setBankCode(initialBankCode)
      setAccountNumber(initialAccountNumber)
      setAccountName(initialAccountName)
      setValidationError(null)
    }
  }, [initialBankCode, initialBankName, initialAccountNumber, initialAccountName])

  const hasCustomInitialBank =
    Boolean(initialValue?.bankCode) &&
    !VIETQR_BANKS.some((bank) => bank.code === initialValue?.bankCode)

  const resolveBankName = (code: string): string => {
    const matched = VIETQR_BANKS.find((bank) => bank.code === code)
    if (matched) {
      return matched.shortName
    }
    if (initialValue && initialValue.bankCode === code && initialValue.bankName) {
      return initialValue.bankName
    }
    return code
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    const trimmedBankCode = bankCode.trim()
    const trimmedAccountNumber = accountNumber.trim()
    const trimmedAccountName = accountName.trim()

    if (!trimmedBankCode) {
      setValidationError('Vui lòng chọn ngân hàng nhận hoàn tiền.')
      return
    }
    if (!ACCOUNT_NUMBER_REGEX.test(trimmedAccountNumber)) {
      setValidationError(
        'Số tài khoản phải gồm 4–32 ký tự chữ hoặc số (không khoảng trắng, không ký tự đặc biệt).',
      )
      return
    }
    if (!trimmedAccountName) {
      setValidationError('Vui lòng nhập tên chủ tài khoản nhận hoàn tiền.')
      return
    }
    if (trimmedAccountName.length > 120) {
      setValidationError('Tên chủ tài khoản không được vượt quá 120 ký tự.')
      return
    }

    setValidationError(null)
    await onSubmit({
      bankCode: trimmedBankCode,
      bankName: resolveBankName(trimmedBankCode),
      accountNumber: trimmedAccountNumber,
      accountName: trimmedAccountName,
    })
  }

  const displayedError = validationError ?? errorMessage ?? null

  return (
    <form
      onSubmit={handleSubmit}
      noValidate
      className="space-y-4 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface-alt)] p-5"
    >
      <div className="space-y-1">
        <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
          <Landmark className="h-4 w-4 text-[var(--color-primary)]" />
          <h3>{title}</h3>
        </div>
        {description && <p className="text-xs text-[#4A636C]">{description}</p>}
      </div>

      {displayedError && (
        <div
          role="alert"
          className="flex items-start gap-2 rounded-xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-3 text-xs font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{displayedError}</span>
        </div>
      )}

      <div className="grid gap-3.5 sm:grid-cols-2">
        <div className="sm:col-span-2">
          <label htmlFor={bankSelectId} className="mb-1.5 block text-xs font-bold text-[#12303A]">
            Ngân hàng nhận hoàn tiền
          </label>
          <select
            id={bankSelectId}
            value={bankCode}
            onChange={(e) => {
              setBankCode(e.target.value)
              if (validationError) setValidationError(null)
            }}
            disabled={isSubmitting}
            className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm text-[#12303A] disabled:opacity-60"
          >
            <option value="">-- Chọn ngân hàng --</option>
            {hasCustomInitialBank && initialValue && (
              <option value={initialValue.bankCode}>
                {initialValue.bankName} ({initialValue.bankCode})
              </option>
            )}
            {VIETQR_BANKS.map((bank) => (
              <option key={bank.code} value={bank.code}>
                {bank.shortName} — {bank.name}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label
            htmlFor={accountNumberId}
            className="mb-1.5 block text-xs font-bold text-[#12303A]"
          >
            Số tài khoản
          </label>
          <input
            id={accountNumberId}
            type="text"
            inputMode="text"
            autoComplete="off"
            value={accountNumber}
            onChange={(e) => {
              setAccountNumber(e.target.value)
              if (validationError) setValidationError(null)
            }}
            disabled={isSubmitting}
            placeholder="Ví dụ: 0123456789"
            className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 font-mono text-sm text-[#12303A] disabled:opacity-60"
          />
        </div>

        <div>
          <label htmlFor={accountNameId} className="mb-1.5 block text-xs font-bold text-[#12303A]">
            Tên chủ tài khoản
          </label>
          <input
            id={accountNameId}
            type="text"
            autoComplete="name"
            value={accountName}
            onChange={(e) => {
              setAccountName(e.target.value)
              if (validationError) setValidationError(null)
            }}
            disabled={isSubmitting}
            placeholder="Ví dụ: NGUYEN VAN AN"
            className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm text-[#12303A] disabled:opacity-60"
          />
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-end gap-2.5 pt-1">
        {onCancel && (
          <button
            type="button"
            disabled={isSubmitting}
            onClick={onCancel}
            className="inline-flex h-9 items-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-[#FAFCFC] disabled:opacity-60"
          >
            {cancelLabel}
          </button>
        )}
        <button
          type="submit"
          disabled={isSubmitting}
          className="btn-press inline-flex h-9 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-60"
        >
          {isSubmitting ? 'Đang gửi...' : submitLabel}
        </button>
      </div>
    </form>
  )
}
