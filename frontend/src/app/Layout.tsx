import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Toolbar from '@mui/material/Toolbar'
import { Link, Outlet, ScrollRestoration, useNavigate } from 'react-router'
import { useAuth } from '../features/auth/context/AuthContext.ts'

export function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  async function handleLogout() {
    // Leaving first: a protected page that saw the session end would redirect to the login page.
    await navigate('/', { flushSync: true })
    logout()
  }

  return (
    <>
      <AppBar position="static">
        <Toolbar component="nav" sx={{ gap: 1 }}>
          <Button component={Link} to="/" color="inherit" sx={{ fontSize: '1.25rem', mr: 'auto', flexShrink: 0 }}>
            Blossom
          </Button>
          {user ? (
            <>
              <Button component={Link} to="/account" color="inherit" sx={{ minWidth: 0 }}>
                <Box component="span" sx={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {user.name}
                </Box>
              </Button>
              <Button color="inherit" onClick={handleLogout} sx={{ flexShrink: 0 }}>
                Log out
              </Button>
            </>
          ) : (
            <>
              <Button component={Link} to="/login" color="inherit">
                Log in
              </Button>
              <Button component={Link} to="/register" color="inherit">
                Register
              </Button>
            </>
          )}
        </Toolbar>
      </AppBar>
      <Container component="main" sx={{ py: 4 }}>
        <Outlet />
      </Container>
      {/* A new page starts at the top. */}
      <ScrollRestoration />
    </>
  )
}
