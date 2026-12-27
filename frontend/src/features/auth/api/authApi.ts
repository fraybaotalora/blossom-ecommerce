import { apiClient } from '../../../shared/api/client.ts'
import type { User } from '../../../shared/session/sessionStore.ts'

export interface Credentials {
  email: string
  password: string
}

export interface Registration extends Credentials {
  name: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  /** Seconds. */
  expiresIn: number
  user: User
}

export async function postLogin(credentials: Credentials) {
  const response = await apiClient.post<LoginResponse>('/auth/login', credentials)
  return response.data
}

export async function postRegistration(registration: Registration) {
  await apiClient.post<User>('/auth/register', registration)
}
