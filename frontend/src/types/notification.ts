import type { BookingStatus } from './booking'

export type NotificationType = 'ORDER' | 'BOOKING' | 'PROGRESS' | 'REMINDER'

export const NOTIFICATION_TYPE_LABELS: Record<NotificationType, string> = {
  ORDER: 'Đơn hàng',
  BOOKING: 'Lịch hẹn',
  PROGRESS: 'Tiến độ Spa',
  REMINDER: 'Nhắc lịch',
}

export interface NotificationItem {
  id: number
  type: NotificationType
  title: string
  content: string
  link: string | null
  read: boolean
  createdAt: string
}

export interface UnreadCountResponse {
  unreadCount: number
}

export interface ListNotificationsParams {
  unreadOnly?: boolean
  page?: number
  size?: number
}

export interface StaffScheduleEvent {
  bookingCode: string
  groomerId: number | null
  status: BookingStatus
  action: string
  occurredAt: string
}
