import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from 'axios'
import { describe, expect, it } from 'vitest'
import { toApiError } from './apiError.ts'

const NO_CONNECTION = 'Cannot reach the server. Check your connection and try again.'
const SERVER_DOWN = 'The server is not available right now. Please try again later.'
const SESSION_ENDED = 'Your session has ended. Please log in again.'
const GENERIC = 'The request could not be completed. Check the information and try again.'
const UNEXPECTED = 'Something went wrong. Please try again.'

function responseError(status: number, data?: unknown) {
  const config = { headers: new AxiosHeaders() } as InternalAxiosRequestConfig
  const response = { status, data, statusText: '', headers: {}, config }
  return new AxiosError(
    `Request failed with status code ${status}`,
    AxiosError.ERR_BAD_REQUEST,
    config,
    undefined,
    response,
  )
}

describe('toApiError', () => {
  it('reports that the server cannot be reached when no response arrived', () => {
    const error = new AxiosError('Network Error', AxiosError.ERR_NETWORK)

    expect(toApiError(error)).toStrictEqual({ message: NO_CONNECTION, fieldErrors: [] })
  })

  it('reports that the server is not available for a 500, without the technical detail', () => {
    const error = responseError(500, { detail: 'NullPointerException at OrderService.java:42' })

    expect(toApiError(error)).toStrictEqual({ status: 500, message: SERVER_DOWN, fieldErrors: [] })
  })

  it('reports that the session has ended for a 401', () => {
    const error = responseError(401, { detail: 'Token expired' })

    expect(toApiError(error)).toStrictEqual({ status: 401, message: SESSION_ENDED, fieldErrors: [] })
  })

  it('shows the detail of a 409, because it explains the conflict', () => {
    const error = responseError(409, { detail: 'Only 2 units of "Rose" are left' })

    expect(toApiError(error)).toStrictEqual({
      status: 409,
      message: 'Only 2 units of "Rose" are left',
      fieldErrors: [],
    })
  })

  it('uses the generic message for a 409 without detail', () => {
    const error = responseError(409, {})

    expect(toApiError(error)).toStrictEqual({ status: 409, message: GENERIC, fieldErrors: [] })
  })

  it('passes the field errors of a 400 on, with the generic message', () => {
    const fieldErrors = [{ field: 'email', message: 'Enter a valid email address' }]
    const error = responseError(400, { detail: 'Validation failed', errors: fieldErrors })

    expect(toApiError(error)).toStrictEqual({ status: 400, message: GENERIC, fieldErrors })
  })

  it.each([
    ['a body without field errors', {}],
    ['a body that is empty', undefined],
  ])('returns no field errors for a 400 with %s', (_name, data) => {
    const error = responseError(400, data)

    expect(toApiError(error)).toStrictEqual({ status: 400, message: GENERIC, fieldErrors: [] })
  })

  it.each([
    ['an Error', new Error('boom: stack trace')],
    ['a thrown text', 'boom: stack trace'],
  ])('reports an unexpected failure for %s, without its technical text', (_name, thrown) => {
    const result = toApiError(thrown)

    expect(result).toStrictEqual({ message: UNEXPECTED, fieldErrors: [] })
    expect(result.message).not.toContain('boom')
  })
})
