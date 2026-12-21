import { Client, type IFrame } from '@stomp/stompjs'
import { API_BASE_URL } from './api'
import { useAuthStore } from '../stores/authStore'

/**
 * Derives the STOMP WebSocket `/ws` endpoint from `VITE_WS_URL` or `API_BASE_URL`.
 */
export function resolveWebSocketUrl(
  explicitWsUrl: string | undefined = import.meta.env.VITE_WS_URL,
  apiBaseUrl: string = API_BASE_URL,
): string {
  const trimmedWs = explicitWsUrl?.trim()
  if (trimmedWs) {
    return trimmedWs.replace(/^https:\/\//i, 'wss://').replace(/^http:\/\//i, 'ws://')
  }

  const base = apiBaseUrl
    .trim()
    .replace(/\/+$/, '')
    .replace(/\/api\/v1$/i, '')
    .replace(/^https:\/\//i, 'wss://')
    .replace(/^http:\/\//i, 'ws://')

  if (base.endsWith('/ws')) {
    return base
  }
  return `${base}/ws`
}

export interface StompClientHandlers {
  onConnect: (frame: IFrame) => void
  onDisconnect: (frame: IFrame) => void
  onWebSocketClose: (event: unknown) => void
  onStompError: (frame: IFrame) => void
}

function buildAuthHeaders(): Record<string, string> {
  const token = useAuthStore.getState().accessToken
  return token ? { Authorization: `Bearer ${token}` } : {}
}

/**
 * Creates a configured `@stomp/stompjs` Client that injects the latest JWT on every connect/reconnect.
 */
export function createStompClient(handlers: StompClientHandlers): Client {
  const client = new Client({
    brokerURL: resolveWebSocketUrl(),
    reconnectDelay: 5000,
    connectHeaders: buildAuthHeaders(),
    beforeConnect: () => {
      client.connectHeaders = buildAuthHeaders()
    },
    onConnect: handlers.onConnect,
    onDisconnect: handlers.onDisconnect,
    onWebSocketClose: handlers.onWebSocketClose,
    onStompError: handlers.onStompError,
  })
  return client
}
