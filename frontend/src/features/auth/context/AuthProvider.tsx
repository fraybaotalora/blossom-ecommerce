import { useEffect, useMemo, useSyncExternalStore, type ReactNode } from 'react'
import { clearSession, getSession, saveSession, subscribeToSession } from '../../../shared/session/sessionStore.ts'
import { postLogin, postRegistration, type Credentials, type Registration } from '../api/authApi.ts'
import { AuthContext, type Auth } from './AuthContext.ts'

// The longest delay that setTimeout accepts.
const MAX_TIMER_DELAY = 2 ** 31 - 1

async function login(credentials: Credentials) {
  const { accessToken, expiresIn, user } = await postLogin(credentials)
  saveSession({ token: accessToken, expiresAt: Date.now() + expiresIn * 1000, user })
}

async function register(registration: Registration) {
  await postRegistration(registration)
  try {
    await login({ email: registration.email, password: registration.password })
    return true
  } catch {
    return false
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  // Renders again whenever the stored session changes, whoever changes it.
  const session = useSyncExternalStore(subscribeToSession, getSession)

  // Ends the session when it expires while the page is open.
  useEffect(() => {
    if (!session) {
      return
    }
    const delay = Math.min(session.expiresAt - Date.now(), MAX_TIMER_DELAY)
    const timer = setTimeout(clearSession, delay)
    return () => clearTimeout(timer)
  }, [session])

  const user = session?.user ?? null
  const auth = useMemo<Auth>(() => ({ user, login, register, logout: clearSession }), [user])

  return <AuthContext value={auth}>{children}</AuthContext>
}
