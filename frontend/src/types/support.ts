import type { UserRole } from './auth'

export type SupportTicketStatus = 'OPEN' | 'ANSWERED' | 'CLOSED'

export const SUPPORT_STATUS_LABELS: Record<SupportTicketStatus, string> = {
  OPEN: 'Chờ phản hồi',
  ANSWERED: 'Đã trả lời',
  CLOSED: 'Đã đóng',
}

export const SUPPORT_STATUS_BADGE_CLASSES: Record<SupportTicketStatus, string> = {
  OPEN: 'bg-[#FFF7E0] text-[#9A6B00]',
  ANSWERED: 'bg-[#ECFDF5] text-[#047857]',
  CLOSED: 'bg-[#F3F6F7] text-[#4A636C]',
}

export interface SupportTicketResponse {
  id: number
  code: string
  customerId: number
  customerName: string
  customerEmail: string
  subject: string
  status: SupportTicketStatus
  unreadByCustomer: boolean
  unreadByAdmin: boolean
  lastMessagePreview: string
  lastMessageAt: string
  createdAt: string
  updatedAt: string
}

export interface SupportMessageResponse {
  id: number
  ticketId: number
  senderId: number
  senderName: string
  senderRole: UserRole
  content: string
  createdAt: string
}

export interface SupportTicketDetailResponse {
  ticket: SupportTicketResponse
  messages: SupportMessageResponse[]
}

export interface CreateSupportTicketRequest {
  subject: string
  message: string
}

export interface SupportMessageRequest {
  content: string
}

export interface AdminListSupportTicketsParams {
  status?: SupportTicketStatus | ''
  unreadOnly?: boolean
  q?: string
  page?: number
  size?: number
}
