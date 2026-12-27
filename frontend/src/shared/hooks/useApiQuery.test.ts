import { act, renderHook, waitFor } from '@testing-library/react'
import { CanceledError } from 'axios'
import { describe, expect, it } from 'vitest'
import { apiClient } from '../api/client.ts'
import { deferred, mockApi, type Reply } from '../../test/api.ts'
import { useApiQuery } from './useApiQuery.ts'

interface Item {
  id: number
  name: string
}

const FIRST: Item = { id: 1, name: 'First' }
const SECOND: Item = { id: 2, name: 'Second' }

function fetchItem(id: number, signal: AbortSignal) {
  return apiClient.get<Item>(`/items/${id}`, { signal }).then((response) => response.data)
}

/** Defined once, as the pages do with useCallback: a new function on every render would ask again each time. */
const loadFirstItem = (signal: AbortSignal) => fetchItem(1, signal)

type Loader = (signal: AbortSignal) => Promise<Item>

function useLoader({ load }: { load: Loader }) {
  return useApiQuery(load)
}

/** Renders the hook with a loader that the test can replace with `rerender({ load })`. */
function renderLoader(load: Loader) {
  return renderHook(useLoader, { initialProps: { load } })
}

describe('useApiQuery', () => {
  describe('answers of the API', () => {
    it('is loading until the answer arrives, then exposes the data', async () => {
      const answer = deferred<Reply>()
      mockApi(() => answer.promise)
      const { result } = renderLoader(loadFirstItem)
      expect(result.current).toMatchObject({ loading: true, data: undefined, error: undefined })

      answer.resolve({ status: 200, data: FIRST })

      await waitFor(() => expect(result.current.loading).toBe(false))
      expect(result.current).toMatchObject({ data: FIRST, error: undefined })
    })

    it('exposes the status and a safe message of a failed request', async () => {
      mockApi(() => ({ status: 500 }))
      const { result } = renderLoader(loadFirstItem)

      await waitFor(() => expect(result.current.loading).toBe(false))
      expect(result.current.error).toStrictEqual({
        status: 500,
        message: 'The server is not available right now. Please try again later.',
        fieldErrors: [],
      })
      expect(result.current.data).toBeUndefined()
    })

    it('reports a request that got no response as a connection problem, without a status', async () => {
      mockApi(() => 'network-error')
      const { result } = renderLoader(loadFirstItem)

      await waitFor(() => expect(result.current.loading).toBe(false))
      expect(result.current.error?.message).toBe('Cannot reach the server. Check your connection and try again.')
      expect(result.current.error?.status).toBeUndefined()
    })
  })

  describe('retry', () => {
    it('sends the request again and replaces the error with the answer', async () => {
      const requests = mockApi(() => (requests.length === 1 ? { status: 500 } : { status: 200, data: FIRST }))
      const { result } = renderLoader(loadFirstItem)
      await waitFor(() => expect(result.current.error?.status).toBe(500))

      act(() => result.current.retry())

      await waitFor(() => expect(result.current.data).toStrictEqual(FIRST))
      expect(result.current.error).toBeUndefined()
      expect(requests.map(({ url }) => url)).toStrictEqual(['/items/1', '/items/1'])
    })

    it('is loading again, without the old error, while the new request is pending', async () => {
      const retried = deferred<Reply>()
      const requests = mockApi(() => (requests.length === 1 ? { status: 500 } : retried.promise))
      const { result } = renderLoader(loadFirstItem)
      await waitFor(() => expect(result.current.error?.status).toBe(500))

      act(() => result.current.retry())

      expect(result.current).toMatchObject({ loading: true, error: undefined })
      retried.resolve({ status: 200, data: SECOND })
      await waitFor(() => expect(result.current.loading).toBe(false))
      expect(result.current.data).toStrictEqual(SECOND)
    })
  })

  describe('changing the request', () => {
    it('keeps the previous data while the next request is loading', async () => {
      const next = deferred<Item>()
      const { result, rerender } = renderLoader(() => Promise.resolve(FIRST))
      await waitFor(() => expect(result.current.data).toStrictEqual(FIRST))

      rerender({ load: () => next.promise })

      expect(result.current).toMatchObject({ loading: true, data: FIRST, error: undefined })
      await act(async () => {
        next.resolve(SECOND)
        await next.promise
      })
      expect(result.current).toMatchObject({ loading: false, data: SECOND, error: undefined })
    })

    it('ignores an older answer that arrives after a newer one, even if it was not cancelled in time', async () => {
      const older = deferred<Item>()
      const newer = deferred<Item>()
      const { result, rerender } = renderLoader(() => older.promise)

      rerender({ load: () => newer.promise })
      await act(async () => {
        newer.resolve(SECOND)
        await newer.promise
      })
      await act(async () => {
        older.resolve(FIRST)
        await older.promise
      })

      expect(result.current).toMatchObject({ loading: false, data: SECOND, error: undefined })
    })

    it('does not report a cancelled request as an error', async () => {
      let abandoned: Promise<Item> | undefined
      const next = deferred<Item>()
      const { result, rerender } = renderLoader((signal) => {
        abandoned = new Promise<Item>((_resolve, reject) => {
          signal.addEventListener('abort', () => reject(new CanceledError()))
        })
        return abandoned
      })

      rerender({ load: () => next.promise })
      await act(async () => {
        await abandoned?.catch(() => undefined)
      })

      expect(result.current).toMatchObject({ loading: true, error: undefined })
      await act(async () => {
        next.resolve(SECOND)
        await next.promise
      })
      expect(result.current).toMatchObject({ loading: false, data: SECOND, error: undefined })
    })

    it('cancels the previous request when a new one replaces it', async () => {
      const signals: AbortSignal[] = []
      const { rerender } = renderLoader((signal) => {
        signals.push(signal)
        return new Promise<Item>(() => {})
      })

      rerender({
        load: (signal) => {
          signals.push(signal)
          return new Promise<Item>(() => {})
        },
      })

      expect(signals.map((signal) => signal.aborted)).toStrictEqual([true, false])
    })
  })

  describe('unmounting', () => {
    it('cancels the pending request when the component unmounts', () => {
      const signals: AbortSignal[] = []
      const { unmount } = renderLoader((signal) => {
        signals.push(signal)
        return new Promise<Item>(() => {})
      })
      expect(signals.map((signal) => signal.aborted)).toStrictEqual([false])

      unmount()

      expect(signals.map((signal) => signal.aborted)).toStrictEqual([true])
    })
  })
})
