import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Typography from '@mui/material/Typography'
import { Link } from 'react-router'
import { useAuth } from '../context/AuthContext.ts'

export function AccountPage() {
  const { user } = useAuth()

  // Behind ProtectedRoute there is always a user. This covers the moment in which the session ends.
  if (!user) {
    return null
  }

  return (
    <>
      <title>My account | Blossom</title>
      <Typography variant="h1" gutterBottom>
        My account
      </Typography>
      <Box component="dl" sx={{ overflowWrap: 'anywhere', '& dt': { fontWeight: 600 }, '& dd': { m: 0, mb: 2 } }}>
        <dt>Name</dt>
        <dd>{user.name}</dd>
        <dt>Email</dt>
        <dd>{user.email}</dd>
        <dt>Account type</dt>
        <dd>{user.role === 'ADMIN' ? 'Administrator' : 'Customer'}</dd>
      </Box>
      <Button component={Link} to="/orders" variant="outlined">
        View my orders
      </Button>
    </>
  )
}
