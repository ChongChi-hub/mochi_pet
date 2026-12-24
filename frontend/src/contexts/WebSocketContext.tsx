import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react'
import type { Client, StompSubscription } from '@stomp/stompjs'
import { useQueryClient } from '@tanstack/react-query'
import { createStompClient } from '../lib/stompClient'
import { useAuthStore } from '../stores/authStore'
import type { NotificationItem } from '../types/notification'

export type WebSocketMessageHandler = (payload: string) => void

export interface WebSocketContextValue {
  connected: boolean
  subscribe: (destination: string, handler: WebSocketMessageHandler) => () => void
}

const DEFAULT_WEBSOCKET_CONTEXT: WebSocketContextValue = {
  connected: false,
  subscribe: () => () => {},
}

const WebSocketContext = createContext<WebSocketContextValue>(DEFAULT_WEBSOCKET_CONTEXT)

const RECONNECT_INVALIDATION_KEYS: ReadonlyArray<readonly string[]> = [
  ['notifications'],
  ['notifications', 'unread-count'],
  ['navigation', 'badges'],
  ['booking'],
  ['bookings'],
  ['admin-bookings'],
  ['admin', 'bookings'],
  ['admin', 'booking'],
  ['staff-bookings'],
  ['staff', 'bookings'],
  ['staff-booking'],
  ['orders'],
  ['admin', 'orders'],
  ['shipper', 'orders'],
  ['customer', 'support'],
  ['admin', 'support'],
  ['admin', 'inventory'],
  ['site-theme'],
]

/**
 * Provides a shared STOMP over WebSocket connection tied to the authenticated session,
 * with automatic reconnect query invalidation and live notification cache syncing.
 */
export function WebSocketProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const accessToken = useAuthStore((state) => state.accessToken)
  const user = useAuthStore((state) => state.user)
  const isAuthenticated = Boolean(accessToken && user)
  const userId = user?.id ?? null

  const [connected, setConnected] = useState(false)
  const connectedRef = useRef(false)
  const clientRef = useRef<Client | null>(null)
  const listenersRef = useRef<Map<string, Set<WebSocketMessageHandler>>>(new Map())
  const stompSubsRef = useRef<Map<string, StompSubscription>>(new Map())

  const ensureDestinationSubscription = useCallback((client: Client, destination: string) => {
    if (stompSubsRef.current.has(destination)) {
      return
    }
    const sub = client.subscribe(destination, (message) => {
      const handlers = listenersRef.current.get(destination)
      if (!handlers || handlers.size === 0) {
        return
      }
      for (const handler of [...handlers]) {
        try {
          handler(message.body)
        } catch {
          // Isolate per-listener failures so other subscribers still receive updates
        }
      }
    })
    stompSubsRef.current.set(destination, sub)
  }, [])

  const subscribe = useCallback(
    (destination: string, handler: WebSocketMessageHandler) => {
      let handlers = listenersRef.current.get(destination)
      if (!handlers) {
        handlers = new Set()
        listenersRef.current.set(destination, handlers)
      }
      handlers.add(handler)

      if (connectedRef.current && clientRef.current) {
        ensureDestinationSubscription(clientRef.current, destination)
      }

      return () => {
        const currentHandlers = listenersRef.current.get(destination)
        if (!currentHandlers) {
          return
        }
        currentHandlers.delete(handler)
        if (currentHandlers.size === 0) {
          listenersRef.current.delete(destination)
          const activeSub = stompSubsRef.current.get(destination)
          if (activeSub) {
            try {
              activeSub.unsubscribe()
            } catch {
              // Ignore unsubscribe errors when socket is already closing
            }
            stompSubsRef.current.delete(destination)
          }
        }
      }
    },
    [ensureDestinationSubscription],
  )

  useEffect(() => {
    if (!isAuthenticated || userId === null) {
      connectedRef.current = false
      setConnected(false)
      stompSubsRef.current.clear()
      if (clientRef.current) {
        const previousClient = clientRef.current
        clientRef.current = null
        void previousClient.deactivate()
      }
      return
    }

    const markDisconnected = (target: Client) => {
      if (clientRef.current !== target) {
        return
      }
      connectedRef.current = false
      setConnected(false)
      stompSubsRef.current.clear()
    }

    const client = createStompClient({
      onConnect: () => {
        if (clientRef.current !== client) {
          return
        }
        connectedRef.current = true
        setConnected(true)
        stompSubsRef.current.clear()

        for (const destination of listenersRef.current.keys()) {
          ensureDestinationSubscription(client, destination)
        }

        for (const queryKey of RECONNECT_INVALIDATION_KEYS) {
          void queryClient.invalidateQueries({ queryKey })
        }
      },
      onDisconnect: () => markDisconnected(client),
      onWebSocketClose: () => markDisconnected(client),
      onStompError: () => markDisconnected(client),
    })

    clientRef.current = client
    client.activate()

    return () => {
      connectedRef.current = false
      setConnected(false)
      stompSubsRef.current.clear()
      if (clientRef.current === client) {
        clientRef.current = null
      }
      void client.deactivate()
    }
  }, [ensureDestinationSubscription, isAuthenticated, queryClient, userId])

  useEffect(() => {
    if (!isAuthenticated) {
      return
    }
    return subscribe('/user/queue/notifications', (payload) => {
      try {
        JSON.parse(payload) as NotificationItem
      } catch {
        return
      }
      void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      void queryClient.invalidateQueries({ queryKey: ['notifications', 'unread-count'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
      void queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] })
      void queryClient.invalidateQueries({ queryKey: ['shipper', 'orders'] })
    })
  }, [isAuthenticated, queryClient, subscribe])

  useEffect(() => {
    if (!isAuthenticated || user?.role !== 'ADMIN') {
      return
    }
    return subscribe('/topic/staff/support', () => {
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      void queryClient.invalidateQueries({ queryKey: ['admin', 'support'] })
    })
  }, [isAuthenticated, queryClient, subscribe, user?.role])

  useEffect(() => {
    if (!isAuthenticated) {
      return
    }
    return subscribe('/topic/theme', (rawPayload) => {
      try {
        const parsed = JSON.parse(rawPayload) as { activeTheme?: string; updatedAt?: string | null }
        if (parsed?.activeTheme) {
          queryClient.setQueryData(['site-theme'], parsed)
        }
      } catch {
        // Ignore malformed payloads
      }
      void queryClient.invalidateQueries({ queryKey: ['site-theme'] })
    })
  }, [isAuthenticated, queryClient, subscribe])

  const value = useMemo<WebSocketContextValue>(
    () => ({
      connected,
      subscribe,
    }),
    [connected, subscribe],
  )

  return <WebSocketContext.Provider value={value}>{children}</WebSocketContext.Provider>
}

/**
 * Reads the WebSocket context, returning a safe disconnected no-op fallback if used outside `<WebSocketProvider>`.
 */
export function useWebSocket(): WebSocketContextValue {
  return useContext(WebSocketContext)
}

/**
 * Subscribes to a STOMP destination and parses incoming JSON payloads safely.
 */
export function useWebSocketSubscription<T = unknown>(
  destination: string | null | undefined,
  onMessage: (data: T) => void,
  enabled = true,
): void {
  const { subscribe } = useWebSocket()
  const onMessageRef = useRef(onMessage)
  onMessageRef.current = onMessage

  useEffect(() => {
    if (!enabled || !destination) {
      return
    }
    return subscribe(destination, (rawPayload) => {
      let parsed: T
      try {
        parsed = JSON.parse(rawPayload) as T
      } catch {
        // Ignore malformed JSON payloads without crashing UI
        return
      }
      onMessageRef.current(parsed)
    })
  }, [destination, enabled, subscribe])
}
