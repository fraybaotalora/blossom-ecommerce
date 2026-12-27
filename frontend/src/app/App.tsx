import CssBaseline from '@mui/material/CssBaseline'
import { ThemeProvider } from '@mui/material/styles'
import { createBrowserRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { AuthProvider } from '../features/auth/context/AuthProvider.tsx'
import { CartProvider } from '../features/cart/context/CartProvider.tsx'
import { routes } from './routes.tsx'
import { theme } from './theme.ts'

const router = createBrowserRouter(routes)

export function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <AuthProvider>
        <CartProvider>
          <RouterProvider router={router} />
        </CartProvider>
      </AuthProvider>
    </ThemeProvider>
  )
}
