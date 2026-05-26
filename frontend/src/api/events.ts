import { fetchEventSource } from '@microsoft/fetch-event-source'
import client from './client'
import type { UserEvent } from '@/types'
import { env } from '@/utils/env'

const TOKEN_KEY = 'auth.token'

export function getRecentEvents(limit = 50, before?: string) {
  return client.get<UserEvent[]>('/events/recent', { params: { limit, before } })
}

interface OpenStreamOpts {
  onMessage: (ev: UserEvent) => void
  onError?: (err: unknown) => void
  /** Optional callback invoked when the SSE connection is confirmed open. */
  onConnected?: () => void
  signal: AbortSignal
}

/**
 * Open the SSE event stream. Returns the underlying fetchEventSource promise
 * which resolves when the stream ends (normally on abort).
 *
 * Reconnection on transient network failure is handled internally by
 * fetchEventSource. We bail out only on `AbortError` (caller-initiated tear
 * down).
 */
export function openEventStream(opts: OpenStreamOpts): Promise<void> {
  const token = localStorage.getItem(TOKEN_KEY)
  const baseUrl = env('API_URL', 'http://localhost:8080')

  return fetchEventSource(`${baseUrl}/events/stream`, {
    method: 'GET',
    headers: token ? { Authorization: `Bearer ${token}` } : {},
    signal: opts.signal,
    openWhenHidden: true,
    onmessage(ev) {
      // Skip the initial `connected` sentinel — surface it as a "live" marker.
      if (ev.event === 'connected') {
        opts.onConnected?.()
        return
      }
      if (!ev.data) return
      try {
        const parsed = JSON.parse(ev.data) as UserEvent
        opts.onMessage(parsed)
      } catch {
        // Swallow malformed payloads silently.
      }
    },
    onerror(err) {
      // Caller decides: surface the error; they may abort or let the library
      // default-retry on transient failures. Returning nothing keeps default
      // retry behaviour; throwing here would stop the loop.
      if (opts.onError) opts.onError(err)
    },
  })
}
