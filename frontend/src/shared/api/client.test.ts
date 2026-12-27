import { AxiosError } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { deferred, mockApi, type Reply } from '../../test/api.ts'
import { loginBody, makeSession } from '../../test/fixtures.ts'
import { getSession, saveSession } from '../session/sessionStore.ts'
import { apiClient } from './client.ts'

const PROTECTED_PATH = '/orders'

describe('apiClient', () => {
  describe('bearer token', () => {
    it('sends the token of the current session', async () => {
      saveSession(makeSession({ token: 'token-a' }))
      const requests = mockApi(() => ({ status: 200, data: [] }))

      await apiClient.get(PROTECTED_PATH)

      expect(requests[0].authorization).toBe('Bearer token-a')
    })

    it('sends no token when nobody is logged in', async () => {
      const requests = mockApi(() => ({ status: 200, data: [] }))

      await apiClient.get(PROTECTED_PATH)

      expect(requests[0].authorization).toBeUndefined()
    })

    it('sends no token when the stored session has expired', async () => {
      saveSession(makeSession({ expiresAt: Date.now() - 1 }))
      const requests = mockApi(() => ({ status: 200, data: [] }))

      await apiClient.get(PROTECTED_PATH)

      expect(requests[0].authorization).toBeUndefined()
    })

    it.each(['/auth/login', '/auth/register'])('sends no token to %s, even when logged in', async (url) => {
      saveSession(makeSession({ token: 'token-a' }))
      const requests = mockApi(() => ({ status: 200, data: loginBody() }))

      await apiClient.post(url, { email: 'ana@example.com', password: 'correct-horse' })

      expect(requests[0].authorization).toBeUndefined()
    })
  })

  describe('401 responses', () => {
    beforeEach(() => {
      saveSession(makeSession({ token: 'token-a' }))
    })

    it('ends the session when the rejected token is the current one', async () => {
      mockApi(() => ({ status: 401 }))

      await expect(apiClient.get(PROTECTED_PATH)).rejects.toMatchObject({ response: { status: 401 } })

      expect(getSession()).toBeNull()
      expect(localStorage.getItem('blossom.session')).toBeNull()
    })

    it('keeps the session when a login is rejected with 401', async () => {
      mockApi(() => ({ status: 401 }))

      await expect(
        apiClient.post('/auth/login', { email: 'ana@example.com', password: 'wrong' }),
      ).rejects.toBeInstanceOf(AxiosError)

      expect(getSession()?.token).toBe('token-a')
    })

    it('keeps a newer session when an older request is rejected late', async () => {
      const gate = deferred<Reply>()
      const requests = mockApi(() => gate.promise)
      const pending = apiClient.get(PROTECTED_PATH)
      await vi.waitFor(() => expect(requests).toHaveLength(1))

      saveSession(makeSession({ token: 'token-b' }))
      gate.resolve({ status: 401 })

      await expect(pending).rejects.toMatchObject({ response: { status: 401 } })
      expect(getSession()?.token).toBe('token-b')
    })

    it.each([
      ['403', { status: 403 }],
      ['404', { status: 404 }],
      ['500', { status: 500 }],
      ['a network failure', 'network-error'],
    ] as const)('keeps the session on %s', async (_name, reply) => {
      mockApi(() => reply)

      await expect(apiClient.get(PROTECTED_PATH)).rejects.toBeInstanceOf(AxiosError)

      expect(getSession()?.token).toBe('token-a')
    })
  })

  describe('catalog paths', () => {
    it.each(['/products', '/products/5'])('sends no token to GET %s, even when logged in', async (url) => {
      saveSession(makeSession({ token: 'token-a' }))
      const requests = mockApi(() => ({ status: 200, data: [] }))

      await apiClient.get(url)

      expect(requests[0].authorization).toBeUndefined()
    })

    it.each([
      ['POST', '/products'],
      ['GET', '/orders/me'],
      ['GET', '/products-other'],
    ])('sends the token to %s %s, which is not a public catalog read', async (method, url) => {
      saveSession(makeSession({ token: 'token-a' }))
      const requests = mockApi(() => ({ status: 200, data: [] }))

      await apiClient.request({ method, url, data: method === 'POST' ? {} : undefined })

      expect(requests[0].authorization).toBe('Bearer token-a')
    })
  })
})
