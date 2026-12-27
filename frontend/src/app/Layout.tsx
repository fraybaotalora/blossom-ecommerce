import AppBar from '@mui/material/AppBar'
import Badge from '@mui/material/Badge'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import IconButton from '@mui/material/IconButton'
import SvgIcon from '@mui/material/SvgIcon'
import Toolbar from '@mui/material/Toolbar'
import { Link, Outlet, ScrollRestoration, useNavigate } from 'react-router'
import { useAuth } from '../features/auth/context/AuthContext.ts'
import { useCart } from '../features/cart/context/CartContext.ts'

const CART_ICON =
  'M2 3h3l1 3h15l-3 9H8L4.5 5H2V3zm7 14a2 2 0 1 1 0 4 2 2 0 0 1 0-4zm8 0a2 2 0 1 1 0 4 2 2 0 0 1 0-4z'

function cartLabel(count: number) {
  return count === 1 ? 'Cart, 1 unit' : `Cart, ${count} units`
}

export function Layout() {
  const { user, logout } = useAuth()
  const { count, clear } = useCart()
  const navigate = useNavigate()

  async function handleLogout() {
    // Leaving first: a protected page that saw the session end would redirect to the login page.
    await navigate('/', { flushSync: true })
    logout()
    // The next person to use this browser starts with an empty cart.
    clear()
  }

  return (
    <>
      <AppBar position="static">
        <Toolbar component="nav" sx={{ gap: 1 }}>
          <Button component={Link} to="/" color="inherit" sx={{ fontSize: '1.25rem', mr: 'auto', flexShrink: 0 }}>
            Blossom
          </Button>
          <IconButton component={Link} to="/cart" color="inherit" aria-label={cartLabel(count)}>
            <Badge badgeContent={count} color="secondary">
              <SvgIcon>
                <path d={CART_ICON} />
              </SvgIcon>
            </Badge>
          </IconButton>
          {user ? (
            <>
              {/* On a phone there is only room for it in the account page. */}
              <Button
                component={Link}
                to="/orders"
                color="inherit"
                sx={{ display: { xs: 'none', sm: 'inline-flex' }, flexShrink: 0 }}
              >
                My orders
              </Button>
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
