import axios from 'axios'
import { env } from '@/utils/env'

const TOKEN_KEY = 'auth.token'
const REFRESH_KEY = 'auth.refresh'

const client = axios.create({
  baseURL: env('API_URL', 'http://localhost:8080'),
  headers: { 'Content-Type': 'application/json' },
})

client.interceptors.request.use((config) => {
  // Read token from localStorage directly to avoid a circular import with useAuth.
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers = config.headers ?? {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Single in-flight refresh shared across concurrent 401s so we don't fire
// N parallel refreshes when a wave of stale-access requests fail at once.
let refreshPromise: Promise<string | null> | null = null

async function attemptRefresh(): Promise<string | null> {
  if (refreshPromise) return refreshPromise
  const refreshToken = localStorage.getItem(REFRESH_KEY)
  if (!refreshToken) return null
  refreshPromise = (async () => {
    try {
      // Use a bare axios call (not `client`) so a 401 on /auth/refresh doesn't
      // recurse back into this same interceptor.
      const res = await axios.post(
        `${client.defaults.baseURL}/auth/refresh`,
        { refreshToken },
        { headers: { 'Content-Type': 'application/json' } },
      )
      const data = res.data as { accessToken: string; refreshToken: string }
      localStorage.setItem(TOKEN_KEY, data.accessToken)
      localStorage.setItem(REFRESH_KEY, data.refreshToken)
      return data.accessToken
    } catch {
      return null
    } finally {
      refreshPromise = null
    }
  })()
  return refreshPromise
}

const TRACKABLE_METHODS = new Set(['post', 'put', 'patch', 'delete'])

// Map HTTP verb → activity-feed type so DELETEs / creates / updates are
// visually distinct from each other and from navigation/auth events.
const TYPE_BY_METHOD: Record<string, string> = {
  post: 'create',
  put: 'update',
  patch: 'update',
  delete: 'delete',
}

client.interceptors.response.use(
  (response) => {
    try {
      const status = response.status
      const method = (response.config.method || '').toLowerCase()
      const url = response.config.url || ''
      if (
        status >= 200 &&
        status < 300 &&
        TRACKABLE_METHODS.has(method) &&
        !url.startsWith('/events') &&
        !url.includes('/auth/google')
      ) {
        // Capture the request body for create/update events so the activity
        // feed shows WHAT was changed, not just that something was. DELETE
        // requests have no body — the URL contains the entity id instead.
        let meta: Record<string, unknown> | undefined
        const rawData = response.config.data as unknown
        if (rawData) {
          try {
            const parsed = typeof rawData === 'string' ? JSON.parse(rawData) : rawData
            if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
              meta = parsed as Record<string, unknown>
            }
          } catch {
            // Non-JSON body — skip meta.
          }
        }

        const type = TYPE_BY_METHOD[method] ?? 'mutation'

        // Lazy dynamic import — avoids a static cycle (useEventTracking pulls
        // useAuth which transitively pulls api/auth which pulls this client).
        void import('@/composables/useEventTracking').then(({ useEventTracking }) => {
          useEventTracking().track(type, {
            route: url,
            target: method.toUpperCase(),
            meta,
          })
        })
      }
    } catch {
      // Never let the tracking path break a successful response.
    }
    return response
  },
  async (error) => {
    const status = error?.response?.status
    const config = error?.config as (typeof error.config & { _authRetry?: boolean }) | undefined
    const url = config?.url || ''

    // First 401 on a normal request: try to refresh the access token and retry
    // once. The _authRetry flag prevents an infinite loop if the retry also 401s.
    if (
      status === 401 &&
      config &&
      !url.includes('/auth/refresh') &&
      !config._authRetry
    ) {
      const newToken = await attemptRefresh()
      if (newToken) {
        config._authRetry = true
        config.headers = config.headers ?? {}
        config.headers.Authorization = `Bearer ${newToken}`
        return client(config)
      }
    }

    if (status === 401) {
      // Refresh wasn't applicable or it failed — drop the session.
      // Lazy imports to avoid circular dependencies (useAuth -> api/auth -> client).
      try {
        const [{ useAuth }, routerModule] = await Promise.all([
          import('@/composables/useAuth'),
          import('@/router'),
        ])
        useAuth().logout()
        const router = routerModule.default
        // Skip the redirect if the router hasn't done its first navigation yet
        // (e.g. 401 from the initial /auth/me during restore). currentRoute.name
        // is undefined until first nav; pushing here would clobber the URL the
        // user is trying to load. The route guard handles the redirect instead.
        if (router.currentRoute.value.name && router.currentRoute.value.name !== 'home') {
          router.push({ name: 'home' })
        }
      } catch {
        // ignore secondary errors
      }
    }
    return Promise.reject(error)
  },
)

export default client
