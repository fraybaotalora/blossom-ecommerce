import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { deferred, mockApi, type Reply } from '../../../test/api.ts'
import { ANA, HOUR_MS, loginBody } from '../../../test/fixtures.ts'
import { renderApp } from '../../../test/renderApp.tsx'
import { getSession } from '../../../shared/session/sessionStore.ts'

const LOGIN = '/auth/login'
const REQUIRED = 'This field is required'

function emailField() {
  return screen.getByRole('textbox', { name: /^Email/ })
}

function passwordField() {
  return screen.getByLabelText(/^Password/)
}

function logInButton() {
  return screen.getByRole('button', { name: 'Log in' })
}

describe('LoginPage', () => {
  it('logs in with the typed credentials and lands on the home page', async () => {
    const requests = mockApi(() => ({ status: 200, data: loginBody() }))
    const router = renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'Ana@Example.com')
    await user.type(passwordField(), 'correct-horse')
    await user.click(logInButton())

    expect(await screen.findByRole('heading', { name: 'Welcome to Blossom' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
    expect(screen.getByText('You are logged in as Ana Pérez.')).toBeInTheDocument()
    expect(requests).toStrictEqual([
      {
        method: 'POST',
        url: LOGIN,
        body: { email: 'Ana@Example.com', password: 'correct-horse' },
        authorization: undefined,
      },
    ])
  })

  it('keeps the session for the time the backend grants', async () => {
    mockApi(() => ({ status: 200, data: loginBody() }))
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()
    const before = Date.now()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'correct-horse')
    await user.click(logInButton())
    await screen.findByRole('heading', { name: 'Welcome to Blossom' })

    const expiresAt = getSession()?.expiresAt
    expect(expiresAt).toBeGreaterThanOrEqual(before + HOUR_MS)
    expect(expiresAt).toBeLessThanOrEqual(Date.now() + HOUR_MS)
  })

  it('shows the required errors and does not call the API when the fields are empty', async () => {
    const requests = mockApi(() => ({ status: 200, data: loginBody() }))
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.click(logInButton())

    expect(await screen.findAllByText(REQUIRED)).toHaveLength(2)
    expect(requests).toHaveLength(0)
  })

  it('rejects a password made only of spaces', async () => {
    const requests = mockApi(() => ({ status: 200, data: loginBody() }))
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), '   ')
    await user.click(logInButton())

    expect(await screen.findByText(REQUIRED)).toBeInTheDocument()
    expect(passwordField()).toHaveAttribute('aria-invalid', 'true')
    expect(requests).toHaveLength(0)
  })

  it('shows an invalid field with aria-invalid and its error as description', async () => {
    mockApi(() => ({ status: 200, data: loginBody() }))
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.click(logInButton())

    await waitFor(() => expect(emailField()).toHaveAttribute('aria-invalid', 'true'))
    expect(emailField()).toHaveAccessibleDescription(REQUIRED)
    expect(passwordField()).toHaveAccessibleDescription(REQUIRED)
  })

  it('shows that the credentials are wrong after a 401 and stays on the login page', async () => {
    mockApi(() => ({ status: 401 }))
    const router = renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'wrong-password')
    await user.click(logInButton())

    expect(await screen.findByText('Incorrect email or password.')).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/login')
    expect(getSession()).toBeNull()
  })

  it('shows a server field error on its field, with aria-invalid', async () => {
    mockApi(() => ({
      status: 400,
      data: { detail: 'Validation failed', errors: [{ field: 'email', message: 'Enter a valid email address' }] },
    }))
    const router = renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'correct-horse')
    await user.click(logInButton())

    await waitFor(() => expect(emailField()).toHaveAttribute('aria-invalid', 'true'))
    expect(emailField()).toHaveAccessibleDescription('Enter a valid email address')
    expect(router.state.location.pathname).toBe('/login')
  })

  it.each<[string, Reply, string]>([
    [
      'the server cannot be reached',
      'network-error',
      'Cannot reach the server. Check your connection and try again.',
    ],
    [
      'the server fails',
      { status: 500 },
      'The server is not available right now. Please try again later.',
    ],
  ])('shows an alert when %s', async (_name, reply, message) => {
    mockApi(() => reply)
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'correct-horse')
    await user.click(logInButton())

    expect(await screen.findByRole('alert')).toHaveTextContent(message)
    expect(getSession()).toBeNull()
  })

  it('disables the button and sends one request while the login is pending, even with repeated Enter', async () => {
    const gate = deferred<Reply>()
    const requests = mockApi(() => gate.promise)
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'correct-horse{Enter}{Enter}{Enter}')

    await waitFor(() => expect(logInButton()).toBeDisabled())
    expect(requests).toHaveLength(1)

    gate.resolve({ status: 200, data: loginBody() })
    expect(await screen.findByRole('heading', { name: 'Welcome to Blossom' })).toBeInTheDocument()
    expect(requests).toHaveLength(1)
  })

  it('does not apply the registration password rules to the login', async () => {
    const requests = mockApi(() => ({ status: 401 }))
    renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'abc')
    await user.click(logInButton())

    expect(await screen.findByText('Incorrect email or password.')).toBeInTheDocument()
    expect(requests).toHaveLength(1)
    expect(requests[0].body).toStrictEqual({ email: 'ana@example.com', password: 'abc' })
    expect(screen.queryByText('Use at least 8 characters')).not.toBeInTheDocument()
  })

  it('can log in again after a failed attempt', async () => {
    let attempt = 0
    mockApi(() => (++attempt === 1 ? { status: 401 } : { status: 200, data: loginBody(ANA) }))
    const router = renderApp('/login')
    await screen.findByRole('heading', { name: 'Log in' })
    const user = userEvent.setup()

    await user.type(emailField(), 'ana@example.com')
    await user.type(passwordField(), 'wrong-password')
    await user.click(logInButton())
    expect(await screen.findByText('Incorrect email or password.')).toBeInTheDocument()

    await user.clear(passwordField())
    await user.type(passwordField(), 'correct-horse')
    await user.click(logInButton())

    expect(await screen.findByRole('heading', { name: 'Welcome to Blossom' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
    expect(getSession()?.user).toStrictEqual(ANA)
  })
})
