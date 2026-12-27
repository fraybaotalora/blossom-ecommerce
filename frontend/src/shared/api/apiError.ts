import axios from 'axios'

export interface FieldError {
  field: string
  message: string
}

export interface ApiError {
  /** Absent when no response arrived. */
  status?: number
  /** Safe to show to the user. */
  message: string
  fieldErrors: FieldError[]
}

/** The parts of the backend's ProblemDetail responses that are used here. */
interface Problem {
  detail?: string
  errors?: FieldError[]
}

/** Turns whatever a request threw into something a screen can show. */
export function toApiError(error: unknown): ApiError {
  if (!axios.isAxiosError<Problem>(error)) {
    return { message: 'Something went wrong. Please try again.', fieldErrors: [] }
  }
  if (!error.response) {
    return { message: 'Cannot reach the server. Check your connection and try again.', fieldErrors: [] }
  }
  const { status, data } = error.response
  return { status, message: messageFor(status, data), fieldErrors: data?.errors ?? [] }
}

function messageFor(status: number, problem: Problem | undefined) {
  // Also the answer of the development proxy when the backend is down.
  if (status >= 500) {
    return 'The server is not available right now. Please try again later.'
  }
  if (status === 401) {
    return 'Your session has ended. Please log in again.'
  }
  // A conflict explains what the user ran into, such as a lack of stock.
  if (status === 409 && problem?.detail) {
    return problem.detail
  }
  return 'The request could not be completed. Check the information and try again.'
}
