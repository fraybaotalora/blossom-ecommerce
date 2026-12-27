import CssBaseline from '@mui/material/CssBaseline'
import { ThemeProvider } from '@mui/material/styles'
import { render } from '@testing-library/react'
import { createMemoryRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { routes } from '../app/routes.tsx'
import { theme } from '../app/theme.ts'
import { AuthProvider } from '../features/auth/context/AuthProvider.tsx'
import { CartProvider } from '../features/cart/context/CartProvider.tsx'

/** Renders the real routes, theme and providers, starting at the given address. */
export function renderApp(path: string) {
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <AuthProvider>
        <CartProvider>
          <RouterProvider router={router} />
        </CartProvider>
      </AuthProvider>
    </ThemeProvider>,
  )
  return router
}
