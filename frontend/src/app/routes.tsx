import type { RouteObject } from 'react-router'
import { AdminRoute } from '../features/auth/components/AdminRoute.tsx'
import { GuestRoute } from '../features/auth/components/GuestRoute.tsx'
import { ProtectedRoute } from '../features/auth/components/ProtectedRoute.tsx'
import { CatalogPage } from '../features/products/pages/CatalogPage.tsx'
import { Loading } from '../shared/components/Loading.tsx'
import { RouteError } from '../shared/components/RouteError.tsx'
import { Layout } from './Layout.tsx'
import { NotFoundPage } from './NotFoundPage.tsx'

// Pages under "lazy" are downloaded the first time they are visited.
export const routes: RouteObject[] = [
  {
    Component: Layout,
    ErrorBoundary: RouteError,
    HydrateFallback: Loading,
    children: [
      {
        // A second boundary, so that an error in a page keeps the app bar on screen.
        ErrorBoundary: RouteError,
        children: [
          // The home page comes with the application, as it is where most visits start.
          { index: true, Component: CatalogPage },
          {
            path: 'products/:id',
            lazy: async () => ({
              Component: (await import('../features/products/pages/ProductDetailPage.tsx')).ProductDetailPage,
            }),
          },
          {
            path: 'cart',
            lazy: async () => ({
              Component: (await import('../features/cart/pages/CartPage.tsx')).CartPage,
            }),
          },
          {
            Component: GuestRoute,
            children: [
              {
                path: 'login',
                lazy: async () => ({
                  Component: (await import('../features/auth/pages/LoginPage.tsx')).LoginPage,
                }),
              },
              {
                path: 'register',
                lazy: async () => ({
                  Component: (await import('../features/auth/pages/RegisterPage.tsx')).RegisterPage,
                }),
              },
            ],
          },
          {
            Component: ProtectedRoute,
            children: [
              {
                path: 'account',
                lazy: async () => ({
                  Component: (await import('../features/auth/pages/AccountPage.tsx')).AccountPage,
                }),
              },
              {
                path: 'orders',
                lazy: async () => ({
                  Component: (await import('../features/orders/pages/OrdersPage.tsx')).OrdersPage,
                }),
              },
              {
                Component: AdminRoute,
                children: [
                  {
                    path: 'products/new',
                    lazy: async () => ({
                      Component: (await import('../features/products/pages/NewProductPage.tsx')).NewProductPage,
                    }),
                  },
                ],
              },
            ],
          },
          { path: '*', Component: NotFoundPage },
        ],
      },
    ],
  },
]
