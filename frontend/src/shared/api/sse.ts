import { useEffect, useMemo, useState } from 'react'
import { toast } from 'sonner'
import { useAuthStore } from '@/shared/stores/auth.store'
import { mapNotification } from './mappers'
import { api, API_BASE } from './client'
import type { NotificationEvent } from './types'

const MAX_NOTIFICATIONS = 50
const MAX_BACKOFF_MS = 30_000

interface StreamTicketResponse {
  ticket?: string
  expiresInSeconds?: number
}

interface SseState {
  notifications: NotificationEvent[]
  connected: boolean
  unreadCount: number
  markAllRead: () => void
  clear: () => void
}

function reconnectDelay(retry: number): number {
  return Math.min(MAX_BACKOFF_MS, 1_000 * 2 ** retry) + Math.floor(Math.random() * 400)
}

function ticketFrom(payload: StreamTicketResponse | string | null): string | null {
  if (typeof payload === 'string') return payload || null
  if (payload && typeof payload.ticket === 'string' && payload.ticket) return payload.ticket
  return null
}

/**
 * Một stream notification cho toàn app: xin vé ngắn hạn qua api.post (có Bearer
 * do interceptor gắn), rồi mở EventSource với vé trên query — EventSource không
 * nhận header Authorization. Vé consume một lần nên mỗi lần đứt đều xin vé mới.
 */
export function useNotificationsSse(): SseState {
  const token = useAuthStore((state) => state.token)
  const [notifications, setNotifications] = useState<NotificationEvent[]>([])
  const [connected, setConnected] = useState(false)

  useEffect(() => {
    if (!token) {
      setConnected(false)
      setNotifications([])
      return
    }

    let disposed = false
    let stopped = false
    let retry = 0
    let reconnectTimer: number | null = null
    let stream: EventSource | null = null
    let ticketRequest: AbortController | null = null

    const closeStream = () => {
      if (stream) {
        stream.close()
        stream = null
      }
    }

    const scheduleReconnect = () => {
      if (disposed || stopped) return
      const delay = reconnectDelay(retry)
      retry += 1
      reconnectTimer = window.setTimeout(connect, delay)
    }

    const handleEvent = (data: string) => {
      if (!data) return
      let parsed: unknown
      try {
        parsed = JSON.parse(data)
      } catch {
        // Bỏ frame không phải JSON; không làm đứt stream.
        return
      }
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return
      const event = mapNotification(parsed as Record<string, unknown>)
      setNotifications((prev) =>
        prev.some((item) => item.id === event.id)
          ? prev
          : [event, ...prev].slice(0, MAX_NOTIFICATIONS),
      )
      toast(event.title, { description: event.message || undefined })
    }

    const connect = async () => {
      if (disposed || stopped) return
      reconnectTimer = null
      ticketRequest = new AbortController()

      try {
        const payload = await api.post<StreamTicketResponse | string>(
          '/notifications/stream-ticket',
          undefined,
          { signal: ticketRequest.signal },
        )
        if (disposed || stopped) return

        // Không log giá trị vé: vé là credential nằm trên query string.
        const ticket = ticketFrom(payload)
        if (!ticket) throw new Error('stream ticket unavailable')
        ticketRequest = null

        closeStream()
        const source = new EventSource(
          `${API_BASE}/notifications/stream?ticket=${encodeURIComponent(ticket)}`,
          { withCredentials: true },
        )
        stream = source

        // event: heartbeat là keep-alive — không có listener nên tự động bỏ qua.
        source.addEventListener('notification', (event) => {
          handleEvent((event as MessageEvent<string>).data)
        })
        // Server báo gap/retention rồi đóng stream: dừng hẳn, không xin vé mới.
        source.addEventListener('stop', () => {
          stopped = true
          if (reconnectTimer !== null) {
            window.clearTimeout(reconnectTimer)
            reconnectTimer = null
          }
          closeStream()
          if (!disposed) setConnected(false)
        })
        source.onmessage = (event) => handleEvent(event.data)
        source.onopen = () => {
          retry = 0
          if (!disposed) setConnected(true)
        }
        source.onerror = () => {
          // EventSource sẽ tự reconnect bằng chính ticket đã consume → đóng ngay.
          closeStream()
          if (!disposed) {
            setConnected(false)
            scheduleReconnect()
          }
        }
      } catch {
        if (!disposed) {
          setConnected(false)
          scheduleReconnect()
        }
      }
    }

    void connect()

    return () => {
      disposed = true
      if (reconnectTimer !== null) {
        window.clearTimeout(reconnectTimer)
        reconnectTimer = null
      }
      ticketRequest?.abort()
      ticketRequest = null
      closeStream()
    }
  }, [token])

  const unreadCount = useMemo(
    () => notifications.filter((item) => !item.read).length,
    [notifications],
  )

  const markAllRead = () =>
    setNotifications((prev) => prev.map((item) => ({ ...item, read: true })))

  const clear = () => setNotifications([])

  return { notifications, connected, unreadCount, markAllRead, clear }
}
