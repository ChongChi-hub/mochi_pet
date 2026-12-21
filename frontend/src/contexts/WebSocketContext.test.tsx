import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, cleanup, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { resolveWebSocketUrl } from '../lib/stompClient'
import { useAuthStore } from '../stores/authStore'
import type { UserSummary } from '../types/auth'
import {
  useWebSocket,
  useWebSocketSubscription,
  WebSocketProvider,
} from './WebSocketContext'

interface MockStompSubscription {
  id: string
  unsubscribe: ReturnType<typeof vi.fn>
}

interface MockClientInstance {
  brokerURL?: string
  connectHeaders: Record<string, string>
  reconnectDelay?: number
  beforeConnect?: () => void | Promise<void>
  onConnect?: (frame: unknown) => void
  onDisconnect?: (frame: unknown) => void
  onWebSocketClose?: (event: unknown) => void
  onStompError?: (frame: unknown) => void
  activate: ReturnType<typeof vi.fn>
  deactivate: ReturnType<typeof vi.fn>
  subscribe: ReturnType<typeof vi.fn>
  handlers: Map<string, (message: { body: string }) => void>
  subscriptions: Map<string, MockStompSubscription>
}

const mockClients = vi.hoisted(() => [] as MockClientInstance[])

vi.mock('@stomp/stompjs', () => {
  class MockClient {
    brokerURL?: string
    connectHeaders: Record<string, string>
    reconnectDelay?: number
    beforeConnect?: () => void | Promise<void>
    onConnect?: (frame: unknown) => void
    onDisconnect?: (frame: unknown) => void
    onWebSocketClose?: (event: unknown) => void
    onStompError?: (frame: unknown) => void
    handlers = new Map<string, (message: { body: string }) => void>()
    subscriptions = new Map<string, MockStompSubscription>()
    activate = vi.fn()
    deactivate = vi.fn(async () => {})
    subscribe = vi.fn((destination: string, cb: (message: { body: string }) => void) => {
      this.handlers.set(destination, cb)
      const sub: MockStompSubscription = {
        id: `sub-${destination}`,
        unsubscribe: vi.fn(() => {
          this.handlers.delete(destination)
          this.subscriptions.delete(destination)
        }),
      }
      this.subscriptions.set(destination, sub)
      return sub
    })

    constructor(config: Partial<MockClientInstance> = {}) {
      this.brokerURL = config.brokerURL
      this.connectHeaders = { ...(config.connectHeaders ?? {}) }
      this.reconnectDelay = config.reconnectDelay
      this.beforeConnect = config.beforeConnect
      this.onConnect = config.onConnect
      this.onDisconnect = config.onDisconnect
      this.onWebSocketClose = config.onWebSocketClose
      this.onStompError = config.onStompError
      mockClients.push(this as unknown as MockClientInstance)
    }
  }

  return { Client: MockClient }
})

const SAMPLE_USER: UserSummary = {
  id: 42,
  email: 'customer@mochipet.vn',
  fullName: 'Nguyễn Minh',
  phone: '0901234567',
  avatarUrl: null,
  role: 'CUSTOMER',
  status: 'ACTIVE',
}

function StatusProbe({
  destination,
  onMessage,
  enabled = true,
}: {
  destination?: string
  onMessage?: (payload: unknown) => void
  enabled?: boolean
}) {
  const { connected, subscribe } = useWebSocket()
  useWebSocketSubscription(destination, onMessage ?? (() => {}), enabled && Boolean(destination))
  return (
    <div>
      <span data-testid="ws-connected">{connected ? 'connected' : 'disconnected'}</span>
      <button type="button" onClick={() => subscribe('/topic/test', () => {})()}>
        noop-check
      </button>
    </div>
  )
}

describe('resolveWebSocketUrl', () => {
  it('derives ws/wss URLs from API base URL and honors explicit VITE_WS_URL', () => {
    expect(resolveWebSocketUrl('', 'http://localhost:8080/api/v1')).toBe('ws://localhost:8080/ws')
    expect(resolveWebSocketUrl(undefined, 'https://api.mochipet.vn/api/v1/')).toBe(
      'wss://api.mochipet.vn/ws',
    )
    expect(resolveWebSocketUrl('wss://ws.mochipet.vn/ws', 'http://localhost:8080/api/v1')).toBe(
      'wss://ws.mochipet.vn/ws',
    )
  })
})

describe('WebSocketContext', () => {
  beforeEach(() => {
    mockClients.length = 0
    useAuthStore.getState().clearAuth()
  })

  afterEach(() => {
    cleanup()
    useAuthStore.getState().clearAuth()
    vi.restoreAllMocks()
  })

  it('falls back safely to disconnected no-op context when rendered without WebSocketProvider', () => {
    render(<StatusProbe destination="/user/queue/bookings/BK-001" />)
    expect(screen.getByTestId('ws-connected').textContent).toBe('disconnected')
    expect(() => screen.getByText('noop-check').click()).not.toThrow()
  })

  it('connects with Bearer JWT header, refreshes token on beforeConnect, and deactivates on logout', async () => {
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-token-1',
      refreshToken: 'refresh-1',
      expiresInSeconds: 900,
      user: SAMPLE_USER,
    })

    render(
      <QueryClientProvider client={queryClient}>
        <WebSocketProvider>
          <StatusProbe />
        </WebSocketProvider>
      </QueryClientProvider>,
    )

    expect(mockClients).toHaveLength(1)
    const client = mockClients[0]
    expect(client.brokerURL).toBe('ws://localhost:8080/ws')
    expect(client.reconnectDelay).toBe(5000)
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer jwt-token-1' })
    expect(client.activate).toHaveBeenCalledTimes(1)

    // Rotate access token before reconnect
    act(() => {
      useAuthStore.getState().setAuth({
        accessToken: 'jwt-token-rotated',
        refreshToken: 'refresh-2',
        expiresInSeconds: 900,
        user: SAMPLE_USER,
      })
    })
    await client.beforeConnect?.()
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer jwt-token-rotated' })

    act(() => {
      client.onConnect?.({})
    })
    expect(screen.getByTestId('ws-connected').textContent).toBe('connected')

    // Logout deactivates client cleanly
    act(() => {
      useAuthStore.getState().clearAuth()
    })
    await waitFor(() => {
      expect(client.deactivate).toHaveBeenCalledTimes(1)
    })
    expect(screen.getByTestId('ws-connected').textContent).toBe('disconnected')
  })

  it('invalidates TanStack Query caches on connect/reconnect and dispatches live notifications & booking messages', () => {
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    const invalidateSpy = vi.spyOn(queryClient, 'invalidateQueries')

    useAuthStore.getState().setAuth({
      accessToken: 'jwt-token-1',
      refreshToken: 'refresh-1',
      expiresInSeconds: 900,
      user: SAMPLE_USER,
    })

    const onBookingMsg = vi.fn()
    const { rerender } = render(
      <QueryClientProvider client={queryClient}>
        <WebSocketProvider>
          <StatusProbe destination="/user/queue/bookings/BK-100" onMessage={onBookingMsg} />
        </WebSocketProvider>
      </QueryClientProvider>,
    )

    const client = mockClients[0]
    act(() => {
      client.onConnect?.({})
    })

    const invalidatedKeys = invalidateSpy.mock.calls.map((call) => call[0]?.queryKey)
    expect(invalidatedKeys).toContainEqual(['notifications'])
    expect(invalidatedKeys).toContainEqual(['notifications', 'unread-count'])
    expect(invalidatedKeys).toContainEqual(['booking'])
    expect(invalidatedKeys).toContainEqual(['bookings'])
    expect(invalidatedKeys).toContainEqual(['admin-bookings'])
    expect(invalidatedKeys).toContainEqual(['admin', 'bookings'])
    expect(invalidatedKeys).toContainEqual(['admin', 'booking'])
    expect(invalidatedKeys).toContainEqual(['staff-bookings'])
    expect(invalidatedKeys).toContainEqual(['staff', 'bookings'])
    expect(invalidatedKeys).toContainEqual(['staff-booking'])

    expect(client.subscribe).toHaveBeenCalledWith('/user/queue/notifications', expect.any(Function))
    expect(client.subscribe).toHaveBeenCalledWith(
      '/user/queue/bookings/BK-100',
      expect.any(Function),
    )

    invalidateSpy.mockClear()

    // Incoming notification on /user/queue/notifications refreshes notification queries
    act(() => {
      client.handlers.get('/user/queue/notifications')?.({
        body: JSON.stringify({
          id: 99,
          type: 'PROGRESS',
          title: 'Bé Mochi đang sấy lông',
          content: 'Cập nhật tiến độ mới',
          link: '/bookings/BK-100',
          read: false,
          createdAt: '2026-12-20T10:00:00Z',
        }),
      })
    })

    const postPushKeys = invalidateSpy.mock.calls.map((call) => call[0]?.queryKey)
    expect(postPushKeys).toContainEqual(['notifications'])
    expect(postPushKeys).toContainEqual(['notifications', 'unread-count'])

    // Incoming booking progress message reaches subscriber
    act(() => {
      client.handlers.get('/user/queue/bookings/BK-100')?.({
        body: JSON.stringify({ id: 5, step: 'DRYING', note: 'Sấy khô nhẹ nhàng' }),
      })
    })
    expect(onBookingMsg).toHaveBeenCalledWith({
      id: 5,
      step: 'DRYING',
      note: 'Sấy khô nhẹ nhàng',
    })

    // Malformed JSON is ignored safely
    expect(() => {
      act(() => {
        client.handlers.get('/user/queue/bookings/BK-100')?.({ body: '{invalid-json' })
      })
    }).not.toThrow()
    expect(onBookingMsg).toHaveBeenCalledTimes(1)

    // Reconnect re-invalidates caches
    invalidateSpy.mockClear()
    act(() => {
      client.onWebSocketClose?.({})
    })
    expect(screen.getByTestId('ws-connected').textContent).toBe('disconnected')

    act(() => {
      client.onConnect?.({})
    })
    expect(screen.getByTestId('ws-connected').textContent).toBe('connected')
    expect(invalidateSpy).toHaveBeenCalled()

    const bookingSub = client.subscriptions.get('/user/queue/bookings/BK-100')
    rerender(
      <QueryClientProvider client={queryClient}>
        <WebSocketProvider>
          <div>No active booking subscription</div>
        </WebSocketProvider>
      </QueryClientProvider>,
    )
    expect(bookingSub?.unsubscribe).toHaveBeenCalled()
  })

  it('isolates subscriber errors and ignores stale client disconnect callbacks', () => {
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    useAuthStore.getState().setAuth({
      accessToken: 'jwt-user-1',
      refreshToken: 'refresh-1',
      expiresInSeconds: 900,
      user: SAMPLE_USER,
    })

    const throwingListener = vi.fn(() => {
      throw new Error('subscriber boom')
    })
    const healthyListener = vi.fn()

    render(
      <QueryClientProvider client={queryClient}>
        <WebSocketProvider>
          <StatusProbe destination="/topic/staff/schedule" onMessage={throwingListener} />
          <StatusProbe destination="/topic/staff/schedule" onMessage={healthyListener} />
        </WebSocketProvider>
      </QueryClientProvider>,
    )

    const client1 = mockClients[0]
    act(() => {
      client1.onConnect?.({})
    })
    expect(screen.getAllByTestId('ws-connected')[0].textContent).toBe('connected')

    // First listener throws, second listener still receives payload without crash
    expect(() => {
      act(() => {
        client1.handlers.get('/topic/staff/schedule')?.({
          body: JSON.stringify({ bookingCode: 'BK-777', action: 'CHECKED_IN' }),
        })
      })
    }).not.toThrow()
    expect(throwingListener).toHaveBeenCalledTimes(1)
    expect(healthyListener).toHaveBeenCalledWith({
      bookingCode: 'BK-777',
      action: 'CHECKED_IN',
    })

    // User switches -> new client2 connects; stale client1 disconnect must not flip connected=false
    act(() => {
      useAuthStore.getState().setAuth({
        accessToken: 'jwt-user-2',
        refreshToken: 'refresh-2',
        expiresInSeconds: 900,
        user: { ...SAMPLE_USER, id: 99 },
      })
    })
    expect(mockClients).toHaveLength(2)
    const client2 = mockClients[1]

    act(() => {
      client2.onConnect?.({})
    })
    expect(screen.getAllByTestId('ws-connected')[0].textContent).toBe('connected')

    act(() => {
      client1.onWebSocketClose?.({})
    })
    expect(screen.getAllByTestId('ws-connected')[0].textContent).toBe('connected')
  })
})
