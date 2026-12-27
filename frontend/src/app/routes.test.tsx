import { act, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { getSession, saveSession } from '../shared/session/sessionStore.ts'
import { mockApi, withEmptyCatalog } from '../test/api.ts'
import { ADMIN, ANA, changeSessionInOtherTab, loginBody, makeSession } from '../test/fixtures.ts'
import { renderApp } from '../test/renderApp.tsx'

const HOME_HEADING = 'Products'

function logInAs(user: typeof ANA) {
  saveSession(makeSession({ user }))
}

function emailField() {
  return screen.getByRole('textbox', { name: /^Email/ })
}

function passwordField() {
  return screen.getByLabelText(/^Password/)
}

describe('routes', () => {
  describe('protected account page', () => {
    it('sends a visitor without a session from /account to the login page', async () => {
      const router = renderApp('/account')

      expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/login')
    })

    it('returns to /account after logging in', async () => {
      mockApi(() => ({ status: 200, data: loginBody(ANA) }))
      const router = renderApp('/account')
      const user = userEvent.setup()
      await screen.findByRole('heading', { name: 'Log in' })

      await user.type(emailField(), 'ana@example.com')
      await user.type(passwordField(), 'correct-horse')
      await user.click(screen.getByRole('button', { name: 'Log in' }))

      expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/account')
    })

    it('returns to the complete address, with its query and hash', async () => {
      mockApi(() => ({ status: 200, data: loginBody(ANA) }))
      const router = renderApp('/account?page=2#details')
      const user = userEvent.setup()
      await screen.findByRole('heading', { name: 'Log in' })

      await user.type(emailField(), 'ana@example.com')
      await user.type(passwordField(), 'correct-horse')
      await user.click(screen.getByRole('button', { name: 'Log in' }))

      expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()
      expect(router.state.location).toMatchObject({ pathname: '/account', search: '?page=2', hash: '#details' })
    })

    it('returns to /account after registering through the registration page', async () => {
      const requests = mockApi((request) =>
        request.url === '/auth/register' ? { status: 201, data: ANA } : { status: 200, data: loginBody(ANA) },
      )
      const router = renderApp('/account')
      const user = userEvent.setup()
      await user.click(await screen.findByRole('link', { name: 'Create an account' }))
      // The page is loaded lazily, so the address only changes once it has arrived.
      await screen.findByRole('heading', { name: 'Create an account' })
      expect(router.state.location.pathname).toBe('/register')

      await user.type(screen.getByRole('textbox', { name: /^Name/ }), 'Ana Pérez')
      await user.type(emailField(), 'ana@example.com')
      await user.type(passwordField(), 'correct-horse')
      await user.click(screen.getByRole('button', { name: 'Register' }))

      expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/account')
      expect(requests.map(({ url }) => url)).toStrictEqual(['/auth/register', '/auth/login'])
    })

    it.each([
      ['a customer', ANA, 'Customer'],
      ['an administrator', ADMIN, 'Administrator'],
    ])('shows the account details of %s', async (_name, account, accountType) => {
      logInAs(account)

      renderApp('/account')

      expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()
      expect(screen.getAllByRole('definition').map((value) => value.textContent)).toStrictEqual([
        account.name,
        account.email,
        accountType,
      ])
    })

    it('logs out from /account and ends on the home page, without passing through the login page', async () => {
      mockApi(withEmptyCatalog())
      logInAs(ANA)
      const router = renderApp('/account')
      const visited: string[] = []
      router.subscribe((state) => visited.push(state.location.pathname))
      const user = userEvent.setup()
      await screen.findByRole('heading', { name: 'My account' })

      await user.click(screen.getByRole('button', { name: 'Log out' }))

      expect(await screen.findByRole('heading', { name: HOME_HEADING })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/')
      expect(visited).not.toContain('/login')
      expect(getSession()).toBeNull()
      expect(screen.getByRole('link', { name: 'Log in' })).toBeInTheDocument()
    })

    it('ends on the login page when the session expires while /account is open', async () => {
      vi.useFakeTimers({ shouldAdvanceTime: true })
      saveSession(makeSession({ expiresAt: Date.now() + 60_000 }))
      const router = renderApp('/account')
      expect(await screen.findByRole('heading', { name: 'My account' })).toBeInTheDocument()

      act(() => {
        vi.advanceTimersByTime(60_000)
      })

      expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/login')
      expect(getSession()).toBeNull()
    })
  })

  describe('guest pages', () => {
    it.each(['/login', '/register'])('sends a logged-in user from %s to the home page', async (path) => {
      mockApi(withEmptyCatalog())
      logInAs(ANA)

      const router = renderApp(path)

      expect(await screen.findByRole('heading', { name: HOME_HEADING })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/')
    })
  })

  describe('changes made in another tab', () => {
    it('shows the logged-out home page when another tab logs out', async () => {
      mockApi(withEmptyCatalog())
      logInAs(ANA)
      renderApp('/')
      expect(await screen.findByRole('link', { name: ANA.name })).toBeInTheDocument()

      act(() => changeSessionInOtherTab(null))

      expect(await screen.findByRole('link', { name: 'Log in' })).toBeInTheDocument()
      expect(screen.getByRole('link', { name: 'Register' })).toBeInTheDocument()
      expect(screen.queryByRole('link', { name: ANA.name })).not.toBeInTheDocument()
      expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument()
      expect(screen.getByRole('heading', { name: HOME_HEADING })).toBeInTheDocument()
    })

    it('shows the logged-in navigation when another tab logs in', async () => {
      mockApi(withEmptyCatalog())
      renderApp('/')
      expect(await screen.findByRole('link', { name: 'Log in' })).toBeInTheDocument()
      expect(screen.queryByRole('button', { name: 'Log out' })).not.toBeInTheDocument()

      act(() => changeSessionInOtherTab(JSON.stringify(makeSession({ user: ANA }))))

      expect(await screen.findByRole('link', { name: ANA.name })).toBeInTheDocument()
      expect(screen.getByRole('button', { name: 'Log out' })).toBeInTheDocument()
      expect(screen.queryByRole('link', { name: 'Log in' })).not.toBeInTheDocument()
      expect(getSession()?.user).toStrictEqual(ANA)
    })
  })

  describe('unknown address', () => {
    it('shows the not-found page', async () => {
      renderApp('/no-such-page')

      expect(await screen.findByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
      expect(document.title).toBe('Page not found | Blossom')
    })
  })
})
