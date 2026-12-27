import { screen, waitFor } from '@testing-library/react'
import userEvent, { type UserEvent } from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { getSession, saveSession } from '../../../shared/session/sessionStore.ts'
import { CATALOG_REQUEST, deferred, mockApi, withEmptyCatalog, type Reply } from '../../../test/api.ts'
import { ADMIN, ANA, loginBody, makeSession } from '../../../test/fixtures.ts'
import { FIELD_GUIDE, OAK_TABLE } from '../../../test/products.ts'
import { renderApp } from '../../../test/renderApp.tsx'

const PATH = '/products/new'
const REQUIRED = 'This field is required'

function field(label: string) {
  return screen.getByLabelText(new RegExp(`^${label}`))
}

function createButton() {
  return screen.getByRole('button', { name: 'Create product' })
}

/** Opens the page as an administrator. */
async function openForm() {
  saveSession(makeSession({ user: ADMIN }))
  const router = renderApp(PATH)
  await screen.findByRole('heading', { name: 'New product' })
  return { router, user: userEvent.setup() }
}

async function fillCommonFields(user: UserEvent) {
  await user.type(field('Name'), 'Oak table')
  await user.type(field('Description'), 'Solid oak.')
  await user.selectOptions(field('Category'), 'HOME')
  await user.type(field('Price'), '1234.50')
}

describe('NewProductPage', () => {
  describe('access', () => {
    it('sends a visitor to the login page and brings an administrator back', async () => {
      mockApi(() => ({ status: 200, data: loginBody(ADMIN) }))
      const router = renderApp(PATH)
      const user = userEvent.setup()
      await screen.findByRole('heading', { name: 'Log in' })

      await user.type(field('Email'), ADMIN.email)
      await user.type(field('Password'), 'correct-horse')
      await user.click(screen.getByRole('button', { name: 'Log in' }))

      expect(await screen.findByRole('heading', { name: 'New product' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe(PATH)
    })

    it('does not show the form to a customer', async () => {
      const requests = mockApi(() => ({ status: 404 }))
      saveSession(makeSession({ user: ANA }))
      renderApp(PATH)

      expect(await screen.findByRole('heading', { name: 'Administrators only' })).toBeInTheDocument()
      expect(screen.queryByRole('button', { name: 'Create product' })).not.toBeInTheDocument()
      expect(requests).toHaveLength(0)
    })

    it('is offered in the catalog to an administrator', async () => {
      mockApi(withEmptyCatalog())
      saveSession(makeSession({ user: ADMIN }))
      renderApp('/')
      await screen.findByText('There are no products yet.')

      expect(screen.getByRole('link', { name: 'New product' })).toHaveAttribute('href', PATH)
    })

    it.each([
      ['a customer', true],
      ['a visitor', false],
    ])('is not offered in the catalog to %s', async (_name, loggedIn) => {
      mockApi(withEmptyCatalog())
      if (loggedIn) {
        saveSession(makeSession({ user: ANA }))
      }
      renderApp('/')
      await screen.findByText('There are no products yet.')

      expect(screen.queryByRole('link', { name: 'New product' })).not.toBeInTheDocument()
    })
  })

  describe('creating', () => {
    it('creates a physical product with the token and shows its detail', async () => {
      const requests = mockApi(({ method }) => ({ status: method === 'POST' ? 201 : 200, data: OAK_TABLE }))
      const { router, user } = await openForm()
      await fillCommonFields(user)
      await user.type(field('Stock'), '0')

      await user.click(createButton())

      expect(await screen.findByRole('heading', { level: 1, name: 'Oak table' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/products/8')
      expect(requests[0]).toStrictEqual({
        method: 'POST',
        url: '/products',
        body: {
          type: 'PHYSICAL',
          name: 'Oak table',
          description: 'Solid oak.',
          category: 'HOME',
          price: 1234.5,
          stock: 0,
        },
        authorization: 'Bearer token-a',
      })
    })

    it('asks for the download address of a digital product, and for neither stock nor weight', async () => {
      const requests = mockApi(({ method }) => ({ status: method === 'POST' ? 201 : 200, data: FIELD_GUIDE }))
      const { user } = await openForm()
      await fillCommonFields(user)
      // Typed before changing the type, so it must not be sent.
      await user.type(field('Stock'), '7')

      await user.selectOptions(field('Type'), 'DIGITAL')
      expect(screen.queryByLabelText(/^Stock/)).not.toBeInTheDocument()
      expect(screen.queryByLabelText(/^Weight/)).not.toBeInTheDocument()
      await user.type(field('Download address'), 'https://downloads.blossom.demo/guide.pdf')
      await user.click(createButton())

      expect(await screen.findByRole('heading', { level: 1, name: 'Field guide' })).toBeInTheDocument()
      expect(requests[0].body).toStrictEqual({
        type: 'DIGITAL',
        name: 'Oak table',
        description: 'Solid oak.',
        category: 'HOME',
        price: 1234.5,
        downloadUrl: 'https://downloads.blossom.demo/guide.pdf',
      })
    })

    it('takes the place of the form in the history, so that going back does not create it again', async () => {
      mockApi(({ method }) => ({ status: method === 'POST' ? 201 : 200, data: OAK_TABLE }))
      const { router, user } = await openForm()
      await fillCommonFields(user)
      await user.type(field('Stock'), '0')

      await user.click(createButton())

      await screen.findByRole('heading', { level: 1, name: 'Oak table' })
      expect(router.state.historyAction).toBe('REPLACE')
    })

    it('returns to the catalog without creating anything with Cancel', async () => {
      const requests = mockApi(withEmptyCatalog())
      const { user } = await openForm()

      await user.click(screen.getByRole('link', { name: 'Cancel' }))

      expect(await screen.findByRole('heading', { name: 'Products' })).toBeInTheDocument()
      await waitFor(() => expect(requests).toStrictEqual([CATALOG_REQUEST]))
    })

    it('sends one request while the answer is pending', async () => {
      const answer = deferred<Reply>()
      const requests = mockApi(({ method }) =>
        method === 'POST' ? answer.promise : { status: 200, data: OAK_TABLE },
      )
      const { user } = await openForm()
      await fillCommonFields(user)
      await user.type(field('Stock'), '5{Enter}{Enter}')

      await waitFor(() => expect(createButton()).toBeDisabled())
      expect(requests).toHaveLength(1)

      answer.resolve({ status: 201, data: OAK_TABLE })
      expect(await screen.findByRole('heading', { level: 1, name: 'Oak table' })).toBeInTheDocument()
      expect(requests.filter(({ method }) => method === 'POST')).toHaveLength(1)
    })
  })

  describe('errors', () => {
    it('explains every missing field and sends nothing', async () => {
      const requests = mockApi(() => ({ status: 201, data: OAK_TABLE }))
      const { user } = await openForm()

      await user.click(createButton())

      await waitFor(() => expect(field('Name')).toHaveAccessibleDescription(REQUIRED))
      for (const label of ['Description', 'Category', 'Price', 'Stock']) {
        expect(field(label)).toHaveAccessibleDescription(REQUIRED)
      }
      expect(field('Weight')).toHaveAccessibleDescription('Optional')
      expect(requests).toHaveLength(0)
    })

    it('shows the errors of the server on their fields and keeps what was typed', async () => {
      mockApi(() => ({
        status: 400,
        data: { errors: [{ field: 'stock', message: 'is required for a physical product' }] },
      }))
      const { router, user } = await openForm()
      await fillCommonFields(user)
      await user.type(field('Stock'), '5')

      await user.click(createButton())

      await waitFor(() => expect(field('Stock')).toHaveAttribute('aria-invalid', 'true'))
      expect(field('Stock')).toHaveAccessibleDescription('is required for a physical product')
      expect(field('Name')).toHaveValue('Oak table')
      expect(router.state.location.pathname).toBe(PATH)
    })

    it('shows a general alert when the server fails, and the form can be sent again', async () => {
      let attempts = 0
      mockApi(({ method }) => {
        attempts += 1
        return attempts === 1 ? { status: 500 } : { status: method === 'POST' ? 201 : 200, data: OAK_TABLE }
      })
      const { user } = await openForm()
      await fillCommonFields(user)
      await user.type(field('Stock'), '5')
      await user.click(createButton())
      expect(await screen.findByRole('alert')).toHaveTextContent('The server is not available right now.')

      await user.click(createButton())

      expect(await screen.findByRole('heading', { level: 1, name: 'Oak table' })).toBeInTheDocument()
    })

    it('leads to the login page when the token is no longer valid', async () => {
      mockApi(() => ({ status: 401 }))
      const { user } = await openForm()
      await fillCommonFields(user)
      await user.type(field('Stock'), '5')

      await user.click(createButton())

      expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
      expect(getSession()).toBeNull()
    })
  })
})
