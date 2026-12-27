import Typography from '@mui/material/Typography'
import { useAuth } from '../features/auth/context/AuthContext.ts'

export function HomePage() {
  const { user } = useAuth()

  return (
    <>
      <title>Blossom</title>
      <Typography variant="h1" gutterBottom>
        Welcome to Blossom
      </Typography>
      <Typography sx={{ overflowWrap: 'anywhere' }}>
        {user ? `You are logged in as ${user.name}.` : 'Log in or create an account to get started.'}
      </Typography>
    </>
  )
}
