import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { CATALOG_REQUEST, mockApi, withEmptyCatalog } from '../../../test/api.ts'
import { ANA, loginBody } from '../../../test/fixtures.ts'
import { renderApp } from '../../../test/renderApp.tsx'
import { getSession } from '../../../shared/session/sessionStore.ts'

const REGISTER = '/auth/register'
const LOGIN = '/auth/login'
const CREATED_NOTICE = 'Your account was created. Log in to continue.'

function nameField() {
  return screen.getByRole('textbox', { name: /^Name/ })
}

function emailField() {
  return screen.getByRole('textbox', { name: /^Email/ })
}

function passwordField() {
  return screen.getByLabelText(/^Password/)
}

function registerButton() {
  return screen.getByRole('button', { name: 'Register' })
}

async function fillForm(name: string, email: string, password: string) {
  const user = userEvent.setup()
  await user.type(nameField(), name)
  await user.type(emailField(), email)
  await user.type(passwordField(), password)
  await user.click(registerButton())
}

describe('RegisterPage', () => {
  it('creates the account, logs in with the same credentials and lands on the home page', async () => {
    const requests = mockApi(
      withEmptyCatalog((request) =>
        request.url === REGISTER ? { status: 201, data: ANA } : { status: 200, data: loginBody(ANA) },
      ),
    )
    const router = renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', 'ana@example.com', 'correct-horse')

    expect(await screen.findByRole('heading', { name: 'Products' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
    expect(screen.getByRole('link', { name: ANA.name })).toBeInTheDocument()
    expect(await screen.findByText('There are no products yet.')).toBeInTheDocument()
    expect(requests.map(({ url, body }) => ({ url, body }))).toStrictEqual([
      { url: REGISTER, body: { name: 'Ana Pérez', email: 'ana@example.com', password: 'correct-horse' } },
      { url: LOGIN, body: { email: 'ana@example.com', password: 'correct-horse' } },
      { url: CATALOG_REQUEST.url, body: undefined },
    ])
  })

  it('sends the email without the spaces around it', async () => {
    const requests = mockApi(
      withEmptyCatalog((request) =>
        request.url === REGISTER ? { status: 201, data: ANA } : { status: 200, data: loginBody(ANA) },
      ),
    )
    renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', '  ana@example.com  ', 'correct-horse')

    expect(await screen.findByRole('heading', { name: 'Products' })).toBeInTheDocument()
    expect(requests[0].body).toMatchObject({ email: 'ana@example.com' })
    expect(requests[1].body).toStrictEqual({ email: 'ana@example.com', password: 'correct-horse' })
  })

  it('does not call the API while a field is invalid, and shows the rule that failed', async () => {
    const requests = mockApi(() => ({ status: 201, data: ANA }))
    renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', 'ana@example.com', 'short')

    expect(await screen.findByText('Use at least 8 characters')).toBeInTheDocument()
    expect(requests).toHaveLength(0)
  })

  it('shows an invalid field with aria-invalid and its error as description', async () => {
    mockApi(() => ({ status: 201, data: ANA }))
    renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })
    const user = userEvent.setup()

    await user.click(registerButton())

    await waitFor(() => expect(nameField()).toHaveAttribute('aria-invalid', 'true'))
    expect(nameField()).toHaveAccessibleDescription('This field is required')
    expect(emailField()).toHaveAccessibleDescription('This field is required')
  })

  it('shows that the email is taken on the email field after a 409', async () => {
    const requests = mockApi(() => ({ status: 409, data: { detail: 'Email already registered' } }))
    const router = renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', 'ana@example.com', 'correct-horse')

    await waitFor(() => expect(emailField()).toHaveAttribute('aria-invalid', 'true'))
    expect(emailField()).toHaveAccessibleDescription('This email is already registered')
    expect(emailField()).toHaveFocus()
    expect(router.state.location.pathname).toBe('/register')
    expect(requests.map(({ url }) => url)).toStrictEqual([REGISTER])
  })

  it('shows the server field errors on their fields', async () => {
    mockApi(() => ({
      status: 400,
      data: {
        detail: 'Validation failed',
        errors: [
          { field: 'name', message: 'Name is required' },
          { field: 'password', message: 'Password is too common' },
        ],
      },
    }))
    renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', 'ana@example.com', 'correct-horse')

    await waitFor(() => expect(nameField()).toHaveAttribute('aria-invalid', 'true'))
    expect(nameField()).toHaveAccessibleDescription('Name is required')
    expect(passwordField()).toHaveAccessibleDescription('Password is too common')
  })

  it('shows a general alert when the server fails, and stays on the registration page', async () => {
    const requests = mockApi(() => ({ status: 500 }))
    const router = renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', 'ana@example.com', 'correct-horse')

    expect(await screen.findByRole('alert')).toHaveTextContent('The server is not available right now.')
    expect(router.state.location.pathname).toBe('/register')
    expect(requests.map(({ url }) => url)).toStrictEqual([REGISTER])
  })

  it('takes the user to the login page with a notice when the account was created but logging in failed', async () => {
    const requests = mockApi((request) => (request.url === REGISTER ? { status: 201, data: ANA } : { status: 500 }))
    const router = renderApp('/register')
    await screen.findByRole('heading', { name: 'Create an account' })

    await fillForm('Ana Pérez', 'ana@example.com', 'correct-horse')

    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/login')
    expect(screen.getByRole('alert')).toHaveTextContent(CREATED_NOTICE)
    expect(getSession()).toBeNull()
    expect(requests.map(({ url }) => url)).toStrictEqual([REGISTER, LOGIN])
  })
})
