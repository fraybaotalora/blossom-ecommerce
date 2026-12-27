// The logged-in session, kept in localStorage so that it survives reloads and is shared by all tabs.
// Plain TypeScript: the HTTP client uses it too, and React subscribes to it in AuthProvider.

export interface User {
  id: number
  name: string
  email: string
  role: 'CUSTOMER' | 'ADMIN'
}

export interface Session {
  token: string
  /** Milliseconds since the epoch. */
  expiresAt: number
  user: User
}

const STORAGE_KEY = 'blossom.session'

const listeners = new Set<() => void>()

// React needs the same object back while nothing changes, so the parsed value is remembered.
let cachedJson: string | null = null
let cachedSession: Session | null = null

/** The current session, or null if there is none, it has expired or the stored value is not valid. */
export function getSession(): Session | null {
  const json = localStorage.getItem(STORAGE_KEY)
  if (json !== cachedJson) {
    cachedJson = json
    cachedSession = parseSession(json)
  }
  return cachedSession && cachedSession.expiresAt > Date.now() ? cachedSession : null
}

export function saveSession(session: Session) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(session))
  notify()
}

export function clearSession() {
  localStorage.removeItem(STORAGE_KEY)
  notify()
}

/** Calls the listener when the session may have changed. Returns the function that unsubscribes. */
export function subscribeToSession(listener: () => void) {
  listeners.add(listener)
  // "storage" reports changes made in other tabs. Timers can be late after the computer sleeps,
  // so the expiry is also checked when the tab becomes visible again.
  window.addEventListener('storage', listener)
  document.addEventListener('visibilitychange', listener)
  return () => {
    listeners.delete(listener)
    window.removeEventListener('storage', listener)
    document.removeEventListener('visibilitychange', listener)
  }
}

function notify() {
  listeners.forEach((listener) => listener())
}

function parseSession(json: string | null): Session | null {
  try {
    const value: unknown = JSON.parse(json ?? 'null')
    return isSession(value) ? value : null
  } catch {
    return null
  }
}

function isSession(value: unknown): value is Session {
  const session = value as Partial<Session> | null
  const user = session?.user
  return (
    typeof session?.token === 'string' &&
    typeof session.expiresAt === 'number' &&
    typeof user?.id === 'number' &&
    typeof user.name === 'string' &&
    typeof user.email === 'string' &&
    (user.role === 'CUSTOMER' || user.role === 'ADMIN')
  )
}
