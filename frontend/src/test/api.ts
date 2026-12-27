import { AxiosError, CanceledError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { apiClient } from '../shared/api/client.ts'

export interface RecordedRequest {
  method: string
  url: string
  /** The parsed JSON body, or undefined when the request has none. */
  body: unknown
  /** The Authorization header as it was sent, if any. */
  authorization: string | undefined
  /** The query parameters that are actually sent. Only present on requests that have some. */
  params?: Record<string, unknown>
  /** Only present on requests that send the header. */
  idempotencyKey?: string
}

/** What the fake backend answers: a status with an optional body, or a request that never got a response. */
export type Reply = { status: number; data?: unknown } | 'network-error'

export type ApiHandler = (request: RecordedRequest) => Reply | Promise<Reply>

const originalAdapter = apiClient.defaults.adapter

/**
 * Replaces the HTTP layer of apiClient with a fake backend. The interceptors still run, so the
 * token and the 401 handling are the real ones. Like the real adapter, a cancelled request rejects
 * with CanceledError. Returns the list of requests, in the order they were sent.
 */
export function mockApi(handler: ApiHandler): RecordedRequest[] {
  const requests: RecordedRequest[] = []

  apiClient.defaults.adapter = async (config: InternalAxiosRequestConfig): Promise<AxiosResponse> => {
    const authorization = config.headers.get('Authorization')
    const idempotencyKey = config.headers.get('Idempotency-Key')
    const request: RecordedRequest = {
      method: (config.method ?? 'get').toUpperCase(),
      url: config.url ?? '',
      body: typeof config.data === 'string' ? JSON.parse(config.data) : undefined,
      authorization: typeof authorization === 'string' ? authorization : undefined,
      ...(config.params ? { params: withoutUndefined(config.params) } : {}),
      ...(typeof idempotencyKey === 'string' ? { idempotencyKey } : {}),
    }
    requests.push(request)

    const reply = await untilAborted(Promise.resolve(handler(request)), config)
    if (reply === 'network-error') {
      throw new AxiosError('Network Error', AxiosError.ERR_NETWORK, config)
    }
    const response: AxiosResponse = {
      data: reply.data ?? '',
      status: reply.status,
      statusText: '',
      headers: {},
      config,
    }
    if (reply.status >= 400) {
      throw new AxiosError(
        `Request failed with status code ${reply.status}`,
        AxiosError.ERR_BAD_REQUEST,
        config,
        undefined,
        response,
      )
    }
    return response
  }

  return requests
}

// Axios leaves out the parameters that are undefined, so the recorded ones do the same.
function withoutUndefined(params: Record<string, unknown>): Record<string, unknown> {
  return Object.fromEntries(Object.entries(params).filter(([, value]) => value !== undefined))
}

/** Rejects with CanceledError as soon as the request is aborted, the way the real adapter does. */
function untilAborted<T>(work: Promise<T>, config: InternalAxiosRequestConfig): Promise<T> {
  // Axios types the signal loosely; the adapter always gets a real AbortSignal from the caller.
  const signal = config.signal as AbortSignal | undefined
  return new Promise<T>((resolve, reject) => {
    const abort = () => reject(new CanceledError(undefined, config))
    if (signal?.aborted) {
      abort()
      return
    }
    signal?.addEventListener('abort', abort, { once: true })
    work.then(resolve, reject).finally(() => signal?.removeEventListener('abort', abort))
  })
}

/** The request that the home page, which is the catalog, sends as soon as it is shown. */
export const CATALOG_REQUEST: RecordedRequest = {
  method: 'GET',
  url: '/products',
  body: undefined,
  authorization: undefined,
  params: { page: 0, size: 12 },
}

/** For tests that pass through the home page: answers its request with no products, and the rest as given. */
export function withEmptyCatalog(handler: ApiHandler = () => ({ status: 404 })): ApiHandler {
  const emptyPage = { content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 }
  return (request) => (request.url === CATALOG_REQUEST.url ? { status: 200, data: emptyPage } : handler(request))
}

/** Puts back the real HTTP layer. Called after each test. */
export function resetApi() {
  apiClient.defaults.adapter = originalAdapter
}

/** A promise that the test settles by hand, to hold a request open. */
export function deferred<T>() {
  let resolve!: (value: T) => void
  const promise = new Promise<T>((done) => {
    resolve = done
  })
  return { promise, resolve }
}
