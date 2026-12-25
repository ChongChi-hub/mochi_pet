import { useEffect, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Bell, CheckCheck, RefreshCw } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { getApiErrorMessage } from '../lib/api'
import { notificationApi } from '../lib/notificationApi'
import {
  NOTIFICATION_TYPE_LABELS,
  type NotificationItem,
  type NotificationType,
} from '../types/notification'

const TYPE_BADGE_CLASSES: Record<NotificationType, string> = {
  ORDER: 'bg-[#FFF3F0] text-[#C2410C]',
  BOOKING: 'bg-[#E6F4F3] text-[#0B6B6A]',
  PROGRESS: 'bg-[#EEF2FF] text-[#3730A3]',
  REMINDER: 'bg-[#FFF7E0] text-[#78350F]',
}

function isSafeInternalPath(link: string | null | undefined): link is string {
  return Boolean(link && link.startsWith('/') && !link.startsWith('//'))
}

function formatNotificationTimeVi(isoString: string): string {
  const date = new Date(isoString)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const diffSeconds = Math.floor((Date.now() - date.getTime()) / 1000)
  if (diffSeconds >= 0 && diffSeconds < 60) {
    return 'Vừa xong'
  }
  const diffMinutes = Math.floor(diffSeconds / 60)
  if (diffMinutes >= 1 && diffMinutes < 60) {
    return `${diffMinutes} phút trước`
  }
  const diffHours = Math.floor(diffMinutes / 60)
  if (diffHours >= 1 && diffHours < 24) {
    return `${diffHours} giờ trước`
  }
  return new Intl.DateTimeFormat('vi-VN', {
    timeZone: 'Asia/Ho_Chi_Minh',
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(date)
}

/**
 * Header notification bell with live unread badge and recent notifications popover.
 */
export function NotificationBell() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const containerRef = useRef<HTMLDivElement | null>(null)
  const [open, setOpen] = useState(false)

  const unreadQuery = useQuery({
    queryKey: ['notifications', 'unread-count'],
    queryFn: () => notificationApi.getUnreadCount(),
  })

  const recentQuery = useQuery({
    queryKey: ['notifications', 'recent'],
    queryFn: () => notificationApi.listNotifications({ page: 0, size: 10 }),
  })

  const markAsReadMutation = useMutation({
    mutationFn: (id: number) => notificationApi.markAsRead(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
    },
  })

  const markAllAsReadMutation = useMutation({
    mutationFn: () => notificationApi.markAllAsRead(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
    },
  })

  useEffect(() => {
    if (!open) {
      return
    }
    const handlePointerDown = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false)
      }
    }
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false)
      }
    }
    document.addEventListener('mousedown', handlePointerDown)
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('mousedown', handlePointerDown)
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [open])

  const unreadCount = unreadQuery.data?.unreadCount ?? 0
  const notifications = recentQuery.data?.items ?? []

  const handleSelectNotification = (item: NotificationItem) => {
    if (!item.read) {
      markAsReadMutation.mutate(item.id)
    }
    setOpen(false)
    if (isSafeInternalPath(item.link)) {
      navigate(item.link)
    }
  }

  const unreadBadgeText = unreadCount > 99 ? '99+' : String(unreadCount)

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        aria-label={unreadCount > 0 ? `Thông báo (${unreadBadgeText} chưa đọc)` : 'Thông báo'}
        aria-expanded={open}
        aria-haspopup="dialog"
        onClick={() => setOpen((prev) => !prev)}
        className="relative inline-flex h-10 w-10 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white text-[#12303A] transition-colors hover:bg-[var(--color-surface)]"
      >
        <Bell className="h-4 w-4 text-[var(--color-primary)]" />
        {unreadCount > 0 && (
          <span
            aria-hidden="true"
            className="absolute -top-1.5 -right-1.5 inline-flex min-w-[20px] items-center justify-center rounded-full bg-[#B91C1C] px-1.5 py-0.5 text-[10px] leading-none font-bold text-white shadow-sm"
          >
            {unreadBadgeText}
          </span>
        )}
      </button>

      {open && (
        <div
          role="dialog"
          aria-label="Danh sách thông báo"
          className="fixed inset-x-4 top-16 z-50 overflow-hidden rounded-2xl border border-[#12303A]/12 bg-white shadow-xl sm:absolute sm:inset-x-auto sm:right-0 sm:top-auto sm:mt-2 sm:w-96"
        >
          <div className="flex items-center justify-between border-b border-[#12303A]/10 bg-[var(--color-surface)]/50 px-4 py-3">
            <div className="flex items-center gap-2">
              <h3 className="text-sm font-bold text-[#12303A]">Thông báo</h3>
              {unreadCount > 0 && (
                <span className="rounded-full bg-[var(--color-badge)] px-2 py-0.5 text-[11px] font-bold text-[#12303A]">
                  {unreadCount} mới
                </span>
              )}
            </div>
            <button
              type="button"
              disabled={unreadCount === 0 || markAllAsReadMutation.isPending}
              onClick={() => markAllAsReadMutation.mutate()}
              className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-semibold text-[var(--color-primary)] transition-colors hover:bg-white disabled:cursor-not-allowed disabled:opacity-45"
            >
              <CheckCheck className="h-3.5 w-3.5" />
              <span>Đọc tất cả</span>
            </button>
          </div>

          <div className="max-h-96 overflow-y-auto divide-y divide-[#12303A]/8">
            {recentQuery.isLoading ? (
              <p className="px-4 py-8 text-center text-xs font-medium text-[#4A636C]">
                Đang tải thông báo...
              </p>
            ) : recentQuery.isError ? (
              <div className="flex flex-col items-center gap-3 px-4 py-6 text-center">
                <p className="text-xs font-medium text-[#9A3412]">
                  {getApiErrorMessage(recentQuery.error, 'Không thể tải danh sách thông báo.')}
                </p>
                <button
                  type="button"
                  onClick={() => void recentQuery.refetch()}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3 py-1.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  <RefreshCw className="h-3.5 w-3.5" />
                  <span>Thử lại</span>
                </button>
              </div>
            ) : notifications.length === 0 ? (
              <p className="px-4 py-8 text-center text-xs font-medium text-[#4A636C]">
                Chưa có thông báo nào.
              </p>
            ) : (
              notifications.map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => handleSelectNotification(item)}
                  className={`flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-[var(--color-surface)]/45 ${
                    item.read ? 'bg-white' : 'bg-[#F4FAF9]'
                  }`}
                >
                  <span
                    aria-hidden="true"
                    className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${
                      item.read ? 'bg-transparent' : 'bg-[var(--color-accent)]'
                    }`}
                  />
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex items-center justify-between gap-2">
                      <span
                        className={`inline-flex rounded-full px-2 py-0.5 text-[10px] font-bold ${TYPE_BADGE_CLASSES[item.type]}`}
                      >
                        {NOTIFICATION_TYPE_LABELS[item.type]}
                      </span>
                      <span className="shrink-0 text-[11px] text-[#4A636C]">
                        {formatNotificationTimeVi(item.createdAt)}
                      </span>
                    </div>
                    <p
                      className={`text-xs leading-snug ${
                        item.read ? 'font-semibold text-[#12303A]' : 'font-bold text-[#12303A]'
                      }`}
                    >
                      {item.title}
                    </p>
                    <p className="line-clamp-2 text-xs leading-relaxed text-[#4A636C]">
                      {item.content}
                    </p>
                  </div>
                </button>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  )
}
