import axios, { type InternalAxiosRequestConfig } from 'axios'
import { clearSession, getSession } from '../session/sessionStore.ts'

export const apiClient = axios.create({ baseURL: '/api', timeout: 10_000 })

// The backend rejects an invalid token even on public routes, so none is sent where none is needed:
// logging in, registering and reading products.
function isPublic({ method, url = '' }: InternalAxiosRequestConfig) {
  return url.startsWith('/auth/') || (method === 'get' && /^\/products(\/|$)/.test(url))
}

apiClient.interceptors.request.use((config) => {
  const session = getSession()
  if (session && !isPublic(config)) {
    config.headers.Authorization = `Bearer ${session.token}`
  }
  return config
})

apiClient.interceptors.response.use(undefined, (error: unknown) => {
  if (axios.isAxiosError(error) && error.response?.status === 401) {
    const session = getSession()
    // Only if the rejected token is still the current one: a late response must not end a newer session.
    if (session && error.config?.headers.Authorization === `Bearer ${session.token}`) {
      clearSession()
    }
  }
  return Promise.reject(error)
})
