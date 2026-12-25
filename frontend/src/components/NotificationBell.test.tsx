import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { notificationApi } from '../lib/notificationApi'
import type { NotificationItem } from '../types/notification'
import { NotificationBell } from './NotificationBell'

const SAMPLE_NOTIFICATIONS: NotificationItem[] = [
  {
    id: 11,
    type: 'PROGRESS',
    title: 'Cập nhật tiến độ Spa',
    content: 'Bé Mochi đang trong bước tắm gội thư giãn.',
    link: '/bookings/BK-001',
    read: false,
    createdAt: new Date(Date.now() - 5 * 60 * 1000).toISOString(),
  },
  {
    id: 12,
    type: 'ORDER',
    title: 'Đơn hàng đã xác nhận',
    content: 'Đơn hàng ORD-2026 đang được chuẩn bị.',
    link: '/orders/ORD-2026',
    read: true,
    createdAt: new Date(Date.now() - 2 * 60 * 60 * 1000).toISOString(),
  },
]

function renderNotificationBell() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/']}>
        <Routes>
          <Route path="/" element={<NotificationBell />} />
          <Route path="/bookings/BK-001" element={<div>Chi tiết Booking BK-001</div>} />
          <Route path="/orders/ORD-2026" element={<div>Chi tiết Đơn ORD-2026</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('NotificationBell', () => {
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
  })

  it('renders unread badge and opens popover with Vietnamese notification details', async () => {
    vi.spyOn(notificationApi, 'getUnreadCount').mockResolvedValue({ unreadCount: 3 })
    vi.spyOn(notificationApi, 'listNotifications').mockResolvedValue({
      items: SAMPLE_NOTIFICATIONS,
      meta: { page: 0, size: 10, total: 2 },
    })

    renderNotificationBell()

    expect(await screen.findByText('3')).toBeTruthy()
    const bellButton = screen.getByRole('button', { name: 'Thông báo (3 chưa đọc)' })
    fireEvent.click(bellButton)

    expect(await screen.findByText('Cập nhật tiến độ Spa')).toBeTruthy()
    const dialog = screen.getByRole('dialog', { name: 'Danh sách thông báo' })
    expect(dialog.className).toContain('fixed')
    expect(dialog.className).toContain('inset-x-4')
    expect(dialog.className).toContain('top-16')
    expect(dialog.className).toContain('sm:absolute')
    expect(dialog.className).toContain('sm:inset-x-auto')
    expect(dialog.className).toContain('sm:right-0')
    expect(dialog.className).toContain('sm:top-auto')
    expect(dialog.className).toContain('sm:mt-2')
    expect(dialog.className).toContain('sm:w-96')
    expect(screen.getByText('Bé Mochi đang trong bước tắm gội thư giãn.')).toBeTruthy()
    expect(screen.getByText('Tiến độ Spa')).toBeTruthy()
    expect(screen.getByText('Đơn hàng')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Đọc tất cả' })).toBeTruthy()
  })

  it('marks unread notification as read and navigates to internal link on click', async () => {
    vi.spyOn(notificationApi, 'getUnreadCount').mockResolvedValue({ unreadCount: 1 })
    vi.spyOn(notificationApi, 'listNotifications').mockResolvedValue({
      items: SAMPLE_NOTIFICATIONS,
      meta: { page: 0, size: 10, total: 2 },
    })
    const markAsReadSpy = vi.spyOn(notificationApi, 'markAsRead').mockResolvedValue({
      ...SAMPLE_NOTIFICATIONS[0],
      read: true,
    })

    renderNotificationBell()

    fireEvent.click(await screen.findByRole('button', { name: /^Thông báo/ }))
    const unreadItem = await screen.findByText('Cập nhật tiến độ Spa')
    fireEvent.click(unreadItem)

    await waitFor(() => {
      expect(markAsReadSpy).toHaveBeenCalledWith(11)
    })
    expect(await screen.findByText('Chi tiết Booking BK-001')).toBeTruthy()
  })

  it('navigates without calling markAsRead when notification is already read', async () => {
    vi.spyOn(notificationApi, 'getUnreadCount').mockResolvedValue({ unreadCount: 0 })
    vi.spyOn(notificationApi, 'listNotifications').mockResolvedValue({
      items: SAMPLE_NOTIFICATIONS,
      meta: { page: 0, size: 10, total: 2 },
    })
    const markAsReadSpy = vi.spyOn(notificationApi, 'markAsRead')

    renderNotificationBell()

    fireEvent.click(await screen.findByRole('button', { name: /^Thông báo/ }))
    const readItem = await screen.findByText('Đơn hàng đã xác nhận')
    fireEvent.click(readItem)

    expect(markAsReadSpy).not.toHaveBeenCalled()
    expect(await screen.findByText('Chi tiết Đơn ORD-2026')).toBeTruthy()
  })

  it('marks all notifications read when clicking Đọc tất cả', async () => {
    const getUnreadSpy = vi
      .spyOn(notificationApi, 'getUnreadCount')
      .mockResolvedValueOnce({ unreadCount: 2 })
      .mockResolvedValue({ unreadCount: 0 })
    vi.spyOn(notificationApi, 'listNotifications').mockResolvedValue({
      items: SAMPLE_NOTIFICATIONS,
      meta: { page: 0, size: 10, total: 2 },
    })
    const markAllSpy = vi
      .spyOn(notificationApi, 'markAllAsRead')
      .mockResolvedValue({ unreadCount: 0 })

    renderNotificationBell()

    expect(await screen.findByText('2')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Thông báo (2 chưa đọc)' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Đọc tất cả' }))

    await waitFor(() => {
      expect(markAllSpy).toHaveBeenCalledTimes(1)
    })
    await waitFor(() => {
      expect(getUnreadSpy).toHaveBeenCalledTimes(2)
      expect(screen.queryByText('2')).toBeNull()
    })
  })

  it('handles empty and error states gracefully with retry button', async () => {
    vi.spyOn(notificationApi, 'getUnreadCount').mockResolvedValue({ unreadCount: 0 })
    const listSpy = vi
      .spyOn(notificationApi, 'listNotifications')
      .mockRejectedValueOnce(new Error('Không thể tải thông báo'))
      .mockResolvedValueOnce({
        items: [],
        meta: { page: 0, size: 10, total: 0 },
      })

    renderNotificationBell()

    fireEvent.click(screen.getByRole('button', { name: 'Thông báo' }))
    expect(await screen.findByText('Không thể tải thông báo')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Thử lại' }))
    await waitFor(() => {
      expect(listSpy).toHaveBeenCalledTimes(2)
    })
    expect(await screen.findByText('Chưa có thông báo nào.')).toBeTruthy()
  })
})
