import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { supportApi } from '../../lib/supportApi'
import type { SupportTicketDetailResponse, SupportTicketResponse } from '../../types/support'
import { AdminSupportPage } from './AdminSupportPage'

const wsHandlers = vi.hoisted(() => new Map<string, Set<(data: unknown) => void>>())

vi.mock('../../contexts/WebSocketContext', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../../contexts/WebSocketContext')>()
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

const TICKET_1: SupportTicketResponse = {
  id: 101,
  code: 'SUP-20261223-AAAA1111',
  customerId: 5,
  customerName: 'Nguyễn Minh Anh',
  customerEmail: 'minhanh@example.com',
  subject: 'Hỏi về phí giao hàng quận 7',
  status: 'OPEN',
  unreadByCustomer: false,
  unreadByAdmin: true,
  lastMessagePreview: 'Shop ơi kiểm tra giúp mình đơn này nhé',
  lastMessageAt: '2026-12-23T10:00:00Z',
  createdAt: '2026-12-23T10:00:00Z',
  updatedAt: '2026-12-23T10:00:00Z',
}

const DETAIL_1: SupportTicketDetailResponse = {
  ticket: { ...TICKET_1, unreadByAdmin: false },
  messages: [
    {
      id: 1,
      ticketId: 101,
      senderId: 5,
      senderName: 'Nguyễn Minh Anh',
      senderRole: 'CUSTOMER',
      content: 'Shop ơi kiểm tra giúp mình đơn này nhé',
      createdAt: '2026-12-23T10:00:00Z',
    },
  ],
}

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <AdminSupportPage />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AdminSupportPage', () => {
  afterEach(() => {
    cleanup()
    wsHandlers.clear()
    vi.restoreAllMocks()
  })

  it('loads queue with unread dot, opens conversation, replies, closes ticket, and handles STOMP live updates', async () => {
    const listSpy = vi
      .spyOn(supportApi, 'listAdminTickets')
      .mockResolvedValue({ items: [TICKET_1], meta: { page: 0, size: 30, total: 1 } })
    const detailSpy = vi.spyOn(supportApi, 'getAdminTicket').mockResolvedValue(DETAIL_1)
    const replySpy = vi.spyOn(supportApi, 'replyAdminTicket').mockResolvedValue({
      ticket: { ...DETAIL_1.ticket, status: 'ANSWERED' },
      messages: [
        ...DETAIL_1.messages,
        {
          id: 2,
          ticketId: 101,
          senderId: 1,
          senderName: 'Admin Mochi',
          senderRole: 'ADMIN',
          content: 'Mochi Pet đã kiểm tra và hỗ trợ bạn rồi ạ.',
          createdAt: '2026-12-23T10:05:00Z',
        },
      ],
    })
    const statusSpy = vi.spyOn(supportApi, 'updateAdminTicketStatus').mockResolvedValue({
      ticket: { ...DETAIL_1.ticket, status: 'CLOSED' },
      messages: DETAIL_1.messages,
    })

    renderPage()

    expect(await screen.findByText('SUP-20261223-AAAA1111')).toBeTruthy()
    expect(screen.getByTestId('unread-dot-101')).toBeTruthy()
    expect(
      await screen.findByRole('heading', { name: 'Hỏi về phí giao hàng quận 7' }),
    ).toBeTruthy()

    const replyInput = screen.getByLabelText('Nội dung phản hồi')
    fireEvent.change(replyInput, {
      target: { value: 'Mochi Pet đã kiểm tra và hỗ trợ bạn rồi ạ.' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Gửi phản hồi' }))

    await waitFor(() => {
      expect(replySpy).toHaveBeenCalledWith(101, 'Mochi Pet đã kiểm tra và hỗ trợ bạn rồi ạ.')
    })
    expect(
      await screen.findByText('Mochi Pet đã kiểm tra và hỗ trợ bạn rồi ạ.'),
    ).toBeTruthy()

    // Trigger live customer message on /topic/staff/support
    const initialListCalls = listSpy.mock.calls.length
    const initialDetailCalls = detailSpy.mock.calls.length
    const handlers = wsHandlers.get('/topic/staff/support')
    expect(handlers && handlers.size).toBeGreaterThan(0)

    await act(async () => {
      handlers?.forEach((cb) =>
        cb({
          id: 3,
          ticketId: 101,
          senderId: 5,
          senderName: 'Nguyễn Minh Anh',
          senderRole: 'CUSTOMER',
          content: 'Cảm ơn shop nhiều!',
          createdAt: '2026-12-23T10:06:00Z',
        }),
      )
    })

    await waitFor(() => {
      expect(listSpy.mock.calls.length).toBeGreaterThan(initialListCalls)
      expect(detailSpy.mock.calls.length).toBeGreaterThan(initialDetailCalls)
    })

    fireEvent.click(screen.getByRole('button', { name: 'Đóng yêu cầu' }))
    await waitFor(() => {
      expect(statusSpy).toHaveBeenCalledWith(101, 'CLOSED')
    })
    expect(await screen.findByRole('button', { name: 'Mở lại' })).toBeTruthy()
  })
})
