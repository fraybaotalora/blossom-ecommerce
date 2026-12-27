import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { apiClient } from '../shared/api/client.ts'

export interface RecordedRequest {
  method: string
  url: string
  /** The parsed JSON body, or undefined when the request has none. */
  body: unknown
  /** The Authorization header as it was sent, if any. */
  authorization: string | undefined
}

/** What the fake backend answers: a status with an optional body, or a request that never got a response. */
export type Reply = { status: number; data?: unknown } | 'network-error'

export type ApiHandler = (request: RecordedRequest) => Reply | Promise<Reply>

const originalAdapter = apiClient.defaults.adapter

/**
 * Replaces the HTTP layer of apiClient with a fake backend. The interceptors still run, so the
 * token and the 401 handling are the real ones. Returns the list of requests, in the order they were sent.
 */
export function mockApi(handler: ApiHandler): RecordedRequest[] {
  const requests: RecordedRequest[] = []

  apiClient.defaults.adapter = async (config: InternalAxiosRequestConfig): Promise<AxiosResponse> => {
    const authorization = config.headers.get('Authorization')
    const request: RecordedRequest = {
      method: (config.method ?? 'get').toUpperCase(),
      url: config.url ?? '',
      body: typeof config.data === 'string' ? JSON.parse(config.data) : undefined,
      authorization: typeof authorization === 'string' ? authorization : undefined,
    }
    requests.push(request)

    const reply = await handler(request)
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
