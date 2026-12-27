import axios from 'axios'
import { clearSession, getSession } from '../session/sessionStore.ts'

export const apiClient = axios.create({ baseURL: '/api', timeout: 10_000 })

apiClient.interceptors.request.use((config) => {
  const session = getSession()
  // The backend rejects an invalid token even on public routes, so logging in must not send one.
  if (session && !config.url?.startsWith('/auth/')) {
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
