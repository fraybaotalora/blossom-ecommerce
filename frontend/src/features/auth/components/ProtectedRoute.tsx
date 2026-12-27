import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../context/AuthContext.ts'
import type { LoginState } from '../navigation.ts'

export function ProtectedRoute() {
  const { user } = useAuth()
  const { pathname, search, hash } = useLocation()

  if (!user) {
    const state: LoginState = { from: pathname + search + hash }
    return <Navigate to="/login" replace state={state} />
  }
  return <Outlet />
}
