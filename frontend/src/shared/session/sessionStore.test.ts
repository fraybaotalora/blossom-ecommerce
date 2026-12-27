import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ANA, makeSession, SESSION_KEY } from '../../test/fixtures.ts'
import { clearSession, getSession, saveSession, subscribeToSession } from './sessionStore.ts'

const NOW = new Date('2026-06-01T10:00:00Z').getTime()

describe('sessionStore', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(NOW)
  })

  describe('saving, reading and clearing', () => {
    it('returns the session that was saved', () => {
      const session = makeSession()

      saveSession(session)

      expect(getSession()).toEqual(session)
    })

    it('returns null when nothing is stored', () => {
      expect(getSession()).toBeNull()
    })

    it('returns null after the session is cleared', () => {
      saveSession(makeSession())

      clearSession()

      expect(getSession()).toBeNull()
    })

    it('keeps the session in localStorage under its own key', () => {
      saveSession(makeSession())

      expect(JSON.parse(localStorage.getItem(SESSION_KEY) ?? 'null')).toEqual(makeSession())
    })
  })

  describe('expiry', () => {
    it('returns the session until the moment it expires', () => {
      saveSession(makeSession({ expiresAt: NOW + 1000 }))

      vi.setSystemTime(NOW + 999)

      expect(getSession()).toEqual(makeSession({ expiresAt: NOW + 1000 }))
    })

    it('returns null from the moment it expires', () => {
      saveSession(makeSession({ expiresAt: NOW + 1000 }))

      vi.setSystemTime(NOW + 1000)

      expect(getSession()).toBeNull()
    })

    it('returns null for a session that expired before the page was opened', () => {
      saveSession(makeSession({ expiresAt: NOW - 1 }))

      expect(getSession()).toBeNull()
    })
  })

  describe('invalid stored values', () => {
    const validSession = makeSession()

    it.each([
      ['text that is not JSON', 'not json'],
      ['a truncated JSON object', '{"token":'],
      ['the JSON null', 'null'],
      ['a session without a user', JSON.stringify({ token: 'token-a', expiresAt: NOW + 1000 })],
      ['a session with an unknown role', JSON.stringify({ ...validSession, user: { ...ANA, role: 'SUPERUSER' } })],
      ['a session whose expiry is text', JSON.stringify({ ...validSession, expiresAt: String(NOW + 1000) })],
      ['a session without a token', JSON.stringify({ ...validSession, token: undefined })],
      ['a user whose id is text', JSON.stringify({ ...validSession, user: { ...ANA, id: '7' } })],
    ])('ignores %s', (_name, stored) => {
      localStorage.setItem(SESSION_KEY, stored)

      expect(getSession()).toBeNull()
    })
  })

  describe('identity of the returned value', () => {
    it('returns the same object while the stored value does not change', () => {
      saveSession(makeSession())

      expect(getSession()).toBe(getSession())
    })

    it('returns a different object once the stored value changes', () => {
      saveSession(makeSession())
      const before = getSession()

      saveSession(makeSession({ token: 'token-b' }))

      expect(getSession()).not.toBe(before)
      expect(getSession()?.token).toBe('token-b')
    })
  })

  describe('listeners', () => {
    const unsubscribers: Array<() => void> = []

    function listen(listener: () => void) {
      const unsubscribe = subscribeToSession(listener)
      unsubscribers.push(unsubscribe)
      return unsubscribe
    }

    afterEach(() => {
      unsubscribers.forEach((unsubscribe) => unsubscribe())
      unsubscribers.length = 0
    })

    it('is notified once when a session is saved', () => {
      const listener = vi.fn()
      listen(listener)

      saveSession(makeSession())

      expect(listener).toHaveBeenCalledTimes(1)
    })

    it('is notified once when the session is cleared', () => {
      saveSession(makeSession())
      const listener = vi.fn()
      listen(listener)

      clearSession()

      expect(listener).toHaveBeenCalledTimes(1)
    })

    it('is notified when another tab changes the storage', () => {
      const listener = vi.fn()
      listen(listener)

      window.dispatchEvent(new StorageEvent('storage', { key: SESSION_KEY }))

      expect(listener).toHaveBeenCalledTimes(1)
    })

    it('is notified when the tab becomes visible again', () => {
      const listener = vi.fn()
      listen(listener)

      document.dispatchEvent(new Event('visibilitychange'))

      expect(listener).toHaveBeenCalledTimes(1)
    })

    it('is no longer notified after unsubscribing', () => {
      const listener = vi.fn()
      const unsubscribe = listen(listener)

      unsubscribe()
      saveSession(makeSession())
      clearSession()
      window.dispatchEvent(new StorageEvent('storage', { key: SESSION_KEY }))
      document.dispatchEvent(new Event('visibilitychange'))

      expect(listener).not.toHaveBeenCalled()
    })
  })
})
