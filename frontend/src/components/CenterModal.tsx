import { useEffect, useId, type ReactNode } from 'react'
import { X } from 'lucide-react'

interface CenterModalProps {
  open: boolean
  onClose: () => void
  title: ReactNode
  subtitle?: ReactNode
  headerActions?: ReactNode
  closeLabel?: string
  maxWidthClassName?: string
  children: ReactNode
}

/**
 * Centered accessible dialog overlay for order/booking/progress details so users
 * don't have to scroll to the bottom of long management tables.
 */
export function CenterModal({
  open,
  onClose,
  title,
  subtitle,
  headerActions,
  closeLabel = 'Đóng',
  maxWidthClassName = 'max-w-4xl',
  children,
}: CenterModalProps) {
  const titleId = useId()

  useEffect(() => {
    if (!open) {
      return
    }
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose()
      }
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', handleKeyDown)
    }
  }, [open, onClose])

  if (!open) {
    return null
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-[#12303A]/55 p-3 backdrop-blur-[2px] sm:p-6"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose()
        }
      }}
    >
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        className={`flex max-h-[90vh] w-full flex-col overflow-hidden rounded-3xl border border-[#12303A]/15 bg-[var(--color-surface-alt)] shadow-2xl ${maxWidthClassName}`}
      >
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#12303A]/10 bg-white px-5 py-4 sm:px-6">
          <div className="min-w-0">
            <div id={titleId} className="font-mono text-base font-bold text-[#12303A] sm:text-lg">
              {title}
            </div>
            {subtitle && <div className="mt-0.5 text-xs text-[#4A636C]">{subtitle}</div>}
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {headerActions}
            <button
              type="button"
              onClick={onClose}
              className="inline-flex h-8 items-center gap-1 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
            >
              <X className="h-3.5 w-3.5" />
              <span>{closeLabel}</span>
            </button>
          </div>
        </div>
        <div className="overflow-y-auto p-5 sm:p-6 space-y-5">{children}</div>
      </section>
    </div>
  )
}
