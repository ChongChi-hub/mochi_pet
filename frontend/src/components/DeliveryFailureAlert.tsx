import { AlertTriangle } from 'lucide-react'
import { formatDateTimeVi } from '../types/commerce'

interface DeliveryFailureAlertProps {
  reason?: string | null
  failedAt?: string | null
  attemptCount?: number | null
  guidance?: string
}

/**
 * Displays delivery failure details (reason, timestamp, attempt count, and optional guidance).
 */
export function DeliveryFailureAlert({
  reason,
  failedAt,
  attemptCount,
  guidance,
}: DeliveryFailureAlertProps) {
  return (
    <div className="space-y-1.5 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-4 text-xs text-[#9A3412]">
      <div className="flex items-center gap-1.5 font-bold">
        <AlertTriangle className="h-4 w-4 shrink-0" />
        <span>Lý do giao không thành công</span>
      </div>
      {reason && <p className="text-sm font-semibold text-[#9A3412]">{reason}</p>}
      <div className="flex flex-wrap gap-x-4 gap-y-1 text-[#9A3412]/90">
        {failedAt && <span>Thời điểm: {formatDateTimeVi(failedAt)}</span>}
        {attemptCount != null && <span>Số lần giao thất bại: {attemptCount}</span>}
      </div>
      {guidance && <p className="pt-0.5 font-medium text-[#9A3412]">{guidance}</p>}
    </div>
  )
}
