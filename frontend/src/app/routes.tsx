import type { RouteObject } from 'react-router'
import { GuestRoute } from '../features/auth/components/GuestRoute.tsx'
import { ProtectedRoute } from '../features/auth/components/ProtectedRoute.tsx'
import { Loading } from '../shared/components/Loading.tsx'
import { RouteError } from '../shared/components/RouteError.tsx'
import { HomePage } from './HomePage.tsx'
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
          { index: true, Component: HomePage },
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
            ],
          },
          { path: '*', Component: NotFoundPage },
        ],
      },
    ],
  },
]
