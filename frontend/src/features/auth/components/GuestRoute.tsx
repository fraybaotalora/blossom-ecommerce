import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../context/AuthContext.ts'
import { redirectPath } from '../navigation.ts'

/**
 * For the login and registration pages. A logged-in user is sent away, which is also what moves the
 * user on right after logging in.
 */
export function GuestRoute() {
  const { user } = useAuth()
  const { state } = useLocation()

  return user ? <Navigate to={redirectPath(state)} replace /> : <Outlet />
}
