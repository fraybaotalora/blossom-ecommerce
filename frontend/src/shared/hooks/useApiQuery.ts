import { useEffect, useState } from 'react'
import { toApiError, type ApiError } from '../api/apiError.ts'

export interface ApiQuery<T> {
  /** The last answer. While loading, it is still the one of the previous request. */
  data?: T
  error?: ApiError
  loading: boolean
  retry: () => void
}

interface Outcome<T> {
  load: (signal: AbortSignal) => Promise<T>
  attempt: number
  data?: T
  error?: ApiError
}

/**
 * Reads from the API, again every time `load` changes, so callers must wrap it in useCallback.
 * The request that is no longer wanted is cancelled, and its answer is never shown.
 */
export function useApiQuery<T>(load: (signal: AbortSignal) => Promise<T>): ApiQuery<T> {
  const [outcome, setOutcome] = useState<Outcome<T>>()
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    // A cancelled request also ends here, as a failure that must not be reported.
    const settle = (result: Pick<Outcome<T>, 'data' | 'error'>) => {
      if (!controller.signal.aborted) {
        setOutcome({ load, attempt, ...result })
      }
    }
    load(controller.signal).then(
      (data) => settle({ data }),
      (error: unknown) => settle({ error: toApiError(error) }),
    )
    return () => controller.abort()
  }, [load, attempt])

  // Loading is derived: the stored outcome belongs to another request until the current one ends.
  const loading = outcome?.load !== load || outcome.attempt !== attempt

  return {
    data: outcome?.data,
    error: loading ? undefined : outcome.error,
    loading,
    retry: () => setAttempt((current) => current + 1),
  }
}
