import { ref, computed } from 'vue'
import type { Role, User } from '@/types'
import { googleLogin, getMe } from '@/api/auth'
import { useEventTracking } from '@/composables/useEventTracking'

const TOKEN_KEY = 'auth.token'
const REFRESH_KEY = 'auth.refresh'

const user = ref<User | null>(null)
const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
// Module-level shared state so every <GoogleSignInButton> instance reflects the
// same "authenticating right now" status — both the navbar and the home-page
// CTA need to spin together.
const loginInFlight = ref(false)

const isAuthenticated = computed(() => user.value !== null && token.value !== null)
const role = computed<Role | null>(() => user.value?.role ?? null)

function persistTokens(access: string | null, refresh: string | null) {
  token.value = access
  if (access) localStorage.setItem(TOKEN_KEY, access)
  else localStorage.removeItem(TOKEN_KEY)
  if (refresh) localStorage.setItem(REFRESH_KEY, refresh)
  else localStorage.removeItem(REFRESH_KEY)
}

function hasRole(...allowed: Role[]): boolean {
  if (!role.value) return false
  return allowed.includes(role.value)
}

async function loginWithGoogleIdToken(idToken: string): Promise<User> {
  loginInFlight.value = true
  try {
    const { data } = await googleLogin(idToken)
    persistTokens(data.accessToken, data.refreshToken)
    user.value = data.user
    useEventTracking().track('login', { meta: { email: data.user.email } })
    return data.user
  } finally {
    loginInFlight.value = false
  }
}

function logout() {
  // Track BEFORE clearing state — track() reads the token synchronously and
  // dispatches fetch() in this same tick, so the request goes out with valid
  // auth headers before persistTokens(null, null) takes effect.
  useEventTracking().track('logout')
  persistTokens(null, null)
  user.value = null
}

// Memoised so multiple callers (main.ts kickoff + router guard on every nav)
// share the same in-flight promise.
let restorePromise: Promise<void> | null = null

function restore(): Promise<void> {
  if (restorePromise) return restorePromise
  return (restorePromise = (async () => {
    const stored = localStorage.getItem(TOKEN_KEY)
    if (!stored) {
      token.value = null
      user.value = null
      return
    }
    token.value = stored
    try {
      const { data } = await getMe()
      user.value = data
    } catch {
      // Silently logout on failure (401 etc.)
      logout()
    }
  })())
}

export function useAuth() {
  return {
    user,
    token,
    isAuthenticated,
    loginInFlight,
    role,
    hasRole,
    loginWithGoogleIdToken,
    logout,
    restore,
  }
}
