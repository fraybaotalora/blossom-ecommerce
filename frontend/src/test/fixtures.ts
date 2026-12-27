import type { LoginResponse } from '../features/auth/api/authApi.ts'
import type { Session, User } from '../shared/session/sessionStore.ts'

export const SESSION_KEY = 'blossom.session'
export const HOUR_MS = 60 * 60 * 1000

export const ANA: User = { id: 7, name: 'Ana Pérez', email: 'ana@example.com', role: 'CUSTOMER' }
export const ADMIN: User = { id: 1, name: 'Blossom Admin', email: 'admin@blossom.example', role: 'ADMIN' }

export function makeSession(overrides: Partial<Session> = {}): Session {
  return { token: 'token-a', expiresAt: Date.now() + HOUR_MS, user: ANA, ...overrides }
}

/** The body the backend sends for a successful login. */
export function loginBody(user: User = ANA, token = 'token-a'): LoginResponse {
  return { accessToken: token, tokenType: 'Bearer', expiresIn: 3600, user }
}

/** Another tab changes the stored session: the browser only reports it as a storage event. */
export function changeSessionInOtherTab(value: string | null) {
  if (value === null) {
    localStorage.removeItem(SESSION_KEY)
  } else {
    localStorage.setItem(SESSION_KEY, value)
  }
  window.dispatchEvent(new StorageEvent('storage', { key: SESSION_KEY }))
}
