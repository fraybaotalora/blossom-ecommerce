// What the login page receives through the router state. It comes from the browser history,
// so it is read as unknown and checked.

export interface LoginState {
  /** The page to return to after logging in. */
  from?: string
  notice?: string
}

/** The remembered page, only if it is a path inside this application. */
export function redirectPath(state: unknown): string {
  const from = (state as LoginState | null)?.from
  // "//host" and "/\host" are addresses of other sites.
  return typeof from === 'string' && /^\/(?![/\\])/.test(from) ? from : '/'
}

export function loginNotice(state: unknown): string | undefined {
  const notice = (state as LoginState | null)?.notice
  return typeof notice === 'string' ? notice : undefined
}
