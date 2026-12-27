import { createContext, useContext } from 'react'
import type { User } from '../../../shared/session/sessionStore.ts'
import type { Credentials, Registration } from '../api/authApi.ts'

export interface Auth {
  user: User | null
  login: (credentials: Credentials) => Promise<void>
  /** Resolves to false if the account was created but logging in to it failed. */
  register: (registration: Registration) => Promise<boolean>
  logout: () => void
}

export const AuthContext = createContext<Auth | null>(null)

export function useAuth(): Auth {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return auth
}
