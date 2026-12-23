import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { navigationApi } from '../lib/navigationApi'
import { supportApi } from '../lib/supportApi'
import { useAuthStore } from '../stores/authStore'
import type { NavigationBadgesResponse } from '../types/navigation'
import type { SupportTicketDetailResponse, SupportTicketResponse } from '../types/support'
import { SupportWidget } from './SupportWidget'

const wsHandlers = vi.hoisted(() => new Map<string, Set<(data: unknown) => void>>())

vi.mock('../contexts/WebSocketContext', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../contexts/WebSocketContext')>()
  const React = await import('react')
  return {
    ...actual,
    useWebSocket: () => ({
      connected: true,
      subscribe: vi.fn(() => () => {}),
    }),
    useWebSocketSubscription: (
      destination: string | null | undefined,
      onMessage: (data: unknown) => void,
      enabled = true,
    ) => {
      const cbRef = React.useRef(onMessage)
      cbRef.current = onMessage
      React.useEffect(() => {
        if (!enabled || !destination) {
          return
        }
        let set = wsHandlers.get(destination)
        if (!set) {
          set = new Set()
          wsHandlers.set(destination, set)
        }
        const wrapper = (data: unknown) => cbRef.current(data)
        set.add(wrapper)
        return () => {
          set?.delete(wrapper)
          if (set && set.size === 0) {
            wsHandlers.delete(destination)
          }
        }
      }, [destination, enabled])
    },
  }
})

const BADGES: NavigationBadgesResponse = {
  adminOrders: 0,
  adminBookings: 0,
  adminInventory: 0,
  adminSupport: 0,
  staffBookings: 0,
  shipperOrders: 0,
  customerOrders: 0,
  customerBookings: 0,
  customerSupport: 2,
  unreadNotifications: 0,
}

const CUSTOMER_TICKET: SupportTicketResponse = {
  id: 21,
  code: 'SUP-20261223-XYZ99999',
  customerId: 7,
  customerName: 'Trần Bảo Ngọc',
  customerEmail: 'ngoc@example.com',
  subject: 'Tư vấn chọn hạt cho mèo con',
  status: 'ANSWERED',
  unreadByCustomer: true,
  unreadByAdmin: false,
  lastMessagePreview: 'Bạn có thể chọn dòng Royal Canin Kitten nhé.',
  lastMessageAt: '2026-12-23T11:00:00Z',
  createdAt: '2026-12-23T10:30:00Z',
  updatedAt: '2026-12-23T11:00:00Z',
}

const CUSTOMER_TICKET_DETAIL: SupportTicketDetailResponse = {
  ticket: { ...CUSTOMER_TICKET, unreadByCustomer: false },
  messages: [
    {
      id: 11,
      ticketId: 21,
      senderId: 7,
      senderName: 'Trần Bảo Ngọc',
      senderRole: 'CUSTOMER',
      content: 'Mèo nhà mình 3 tháng tuổi ăn loại nào hợp?',
      createdAt: '2026-12-23T10:30:00Z',
    },
    {
      id: 12,
      ticketId: 21,
      senderId: 1,
      senderName: 'Admin Mochi',
      senderRole: 'ADMIN',
      content: 'Bạn có thể chọn dòng Royal Canin Kitten nhé.',
      createdAt: '2026-12-23T11:00:00Z',
    },
  ],
}

function setCustomerAuth(role: 'CUSTOMER' | 'ADMIN' = 'CUSTOMER') {
  useAuthStore.getState().setAuth({
    accessToken: 'token-abc',
    refreshToken: 'refresh-abc',
    expiresInSeconds: 900,
    user: {
      id: 7,
      email: 'ngoc@example.com',
      fullName: 'Trần Bảo Ngọc',
      phone: null,
      avatarUrl: null,
      role,
      status: 'ACTIVE',
    },
  })
}

function renderWidget() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <SupportWidget />
    </QueryClientProvider>,
  )
}

describe('SupportWidget', () => {
  afterEach(() => {
    cleanup()
    wsHandlers.clear()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('does not render for unauthenticated or non-CUSTOMER roles', () => {
    renderWidget()
    expect(screen.queryByRole('button', { name: 'Hỗ trợ khách hàng CSKH' })).toBeNull()

    act(() => {
      setCustomerAuth('ADMIN')
    })
    expect(screen.queryByRole('button', { name: 'Hỗ trợ khách hàng CSKH' })).toBeNull()
  })

  it('renders unread badge for CUSTOMER, opens panel, creates ticket, and subscribes to STOMP queues', async () => {
    setCustomerAuth('CUSTOMER')
    const badgeSpy = vi.spyOn(navigationApi, 'getBadges').mockResolvedValue(BADGES)
    vi.spyOn(supportApi, 'listCustomerTickets').mockResolvedValue({
      items: [CUSTOMER_TICKET],
      meta: { page: 0, size: 20, total: 1 },
    })
    const createdTicketDetail: SupportTicketDetailResponse = {
      ticket: {
        ...CUSTOMER_TICKET,
        id: 22,
        code: 'SUP-20261223-NEW00001',
        subject: 'Đổi địa chỉ giao hàng',
        status: 'OPEN',
        unreadByCustomer: false,
      },
      messages: [
        {
          id: 20,
          ticketId: 22,
          senderId: 7,
          senderName: 'Trần Bảo Ngọc',
          senderRole: 'CUSTOMER',
          content: 'Mình muốn đổi sang Quận 3',
          createdAt: '2026-12-23T12:00:00Z',
        },
      ],
    }
    const createSpy = vi
      .spyOn(supportApi, 'createCustomerTicket')
      .mockResolvedValue(createdTicketDetail)
    const getTicketSpy = vi
      .spyOn(supportApi, 'getCustomerTicket')
      .mockImplementation(async (id) =>
        id === 22 ? createdTicketDetail : CUSTOMER_TICKET_DETAIL,
      )

    renderWidget()

    expect((await screen.findByTestId('support-unread-badge')).textContent).toBe('2')

    fireEvent.click(screen.getByRole('button', { name: 'Hỗ trợ khách hàng CSKH' }))
    expect(await screen.findByText('SUP-20261223-XYZ99999')).toBeTruthy()

    // Open new ticket form
    fireEvent.click(screen.getByRole('button', { name: 'Gửi yêu cầu hỗ trợ mới' }))
    fireEvent.change(screen.getByLabelText('Tiêu đề'), {
      target: { value: 'Đổi địa chỉ giao hàng' },
    })
    fireEvent.change(screen.getByLabelText('Nội dung phản ánh'), {
      target: { value: 'Mình muốn đổi sang Quận 3' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Gửi yêu cầu' }))

    await waitFor(() => {
      expect(createSpy).toHaveBeenCalledWith({
        subject: 'Đổi địa chỉ giao hàng',
        message: 'Mình muốn đổi sang Quận 3',
      })
    })
    expect(await screen.findByText('Mình muốn đổi sang Quận 3')).toBeTruthy()

    // Should subscribe to /user/queue/support and /user/queue/support/22
    expect(wsHandlers.has('/user/queue/support')).toBe(true)
    expect(wsHandlers.has('/user/queue/support/22')).toBe(true)

    const initialBadgeCalls = badgeSpy.mock.calls.length
    await act(async () => {
      wsHandlers.get('/user/queue/support')?.forEach((cb) =>
        cb({
          id: 21,
          ticketId: 22,
          senderId: 1,
          senderName: 'Admin Mochi',
          senderRole: 'ADMIN',
          content: 'Đã cập nhật địa chỉ giúp bạn!',
          createdAt: '2026-12-23T12:01:00Z',
        }),
      )
    })

    await waitFor(() => {
      expect(badgeSpy.mock.calls.length).toBeGreaterThan(initialBadgeCalls)
      expect(getTicketSpy).toHaveBeenCalledWith(22)
    })
  })

  it('resets open panel, activeTicketId, and draft inputs when user logs out or switches customer accounts', async () => {
    setCustomerAuth('CUSTOMER')
    vi.spyOn(navigationApi, 'getBadges').mockResolvedValue(BADGES)
    vi.spyOn(supportApi, 'listCustomerTickets').mockResolvedValue({
      items: [CUSTOMER_TICKET],
      meta: { page: 0, size: 20, total: 1 },
    })
    const getTicketSpy = vi
      .spyOn(supportApi, 'getCustomerTicket')
      .mockResolvedValue(CUSTOMER_TICKET_DETAIL)

    renderWidget()

    fireEvent.click(screen.getByRole('button', { name: 'Hỗ trợ khách hàng CSKH' }))
    fireEvent.click(await screen.findByText('Tư vấn chọn hạt cho mèo con'))
    await waitFor(() => {
      expect(getTicketSpy).toHaveBeenCalledWith(21)
    })

    // Switch to another customer account -> widget resets closed and does NOT fetch Customer A's ticket 21 again
    getTicketSpy.mockClear()
    act(() => {
      useAuthStore.getState().setAuth({
        accessToken: 'jwt-customer-b',
        refreshToken: 'rt-customer-b',
        expiresInSeconds: 900,
        user: {
          id: 88,
          email: 'customer.b@mochipet.local',
          fullName: 'Khách hàng B',
          phone: '0909888777',
          avatarUrl: null,
          role: 'CUSTOMER',
          status: 'ACTIVE',
        },
      })
    })

    expect(screen.queryByText('SUP-20261223-XYZ99999')).toBeNull()
    expect(getTicketSpy).not.toHaveBeenCalled()
  })
})
