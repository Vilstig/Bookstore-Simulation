import { useAuth } from '@/composables/useAuth'
import { env } from '@/utils/env'

const TOKEN_KEY = 'auth.token'

interface TrackProps {
  route?: string
  target?: string
  meta?: Record<string, unknown>
}

/**
 * Lightweight client-side event tracker.
 *
 * - Skips silently if the user is not authenticated.
 * - Uses `fetch(..., { keepalive: true })` so events survive `pagehide`/unload
 *   while still being able to send the `Authorization` header (which
 *   `navigator.sendBeacon` cannot do).
 * - All errors are swallowed — analytics must never break the app.
 */
export function useEventTracking() {
  const { isAuthenticated } = useAuth()

  function track(type: string, props?: TrackProps): void {
    if (!isAuthenticated.value) return

    try {
      const token = localStorage.getItem(TOKEN_KEY)
      if (!token) return

      const body: Record<string, unknown> = { type }
      if (props?.route !== undefined && props.route !== null) body.route = props.route
      if (props?.target !== undefined && props.target !== null) body.target = props.target
      if (props?.meta !== undefined && props.meta !== null) body.meta = props.meta

      const baseUrl = env('API_URL', 'http://localhost:8080')

      void fetch(`${baseUrl}/events`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(body),
        keepalive: true,
      }).catch((err) => {
        // Swallow — analytics must never break the app.
        console.debug('[track] fetch failed', err)
      })
    } catch (err) {
      // Defensive: anything thrown synchronously (e.g. JSON.stringify) gets eaten.
      console.debug('[track] threw', err)
    }
  }

  return { track }
}
