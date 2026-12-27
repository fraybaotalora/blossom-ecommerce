import Typography from '@mui/material/Typography'
import { Outlet } from 'react-router'
import { useAuth } from '../context/AuthContext.ts'

/**
 * Goes inside ProtectedRoute, so there is a user. It only spares others a form that would fail:
 * the backend is what stops anyone who is not an administrator.
 */
export function AdminRoute() {
  const { user } = useAuth()

  if (user?.role !== 'ADMIN') {
    return (
      <>
        <title>Administrators only | Blossom</title>
        <Typography variant="h1" gutterBottom>
          Administrators only
        </Typography>
        <Typography>Your account does not have access to this page.</Typography>
      </>
    )
  }
  return <Outlet />
}
