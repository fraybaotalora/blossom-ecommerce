import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { deferred, mockApi, type Reply } from '../../../test/api.ts'
import { ANA, makeSession } from '../../../test/fixtures.ts'
import { renderApp } from '../../../test/renderApp.tsx'
import { DESK_LAMP, FIELD_GUIDE, OAK_TABLE, productPage } from '../../../test/products.ts'
import { saveSession } from '../../../shared/session/sessionStore.ts'
import type { Product } from '../api/productsApi.ts'

const NOT_FOUND_TEXT = 'This product does not exist or is no longer available.'

/** Answers the detail of the given product, and 404 for any other address. */
function mockProduct(product: Product) {
  return mockApi((request) =>
    request.url === `/products/${product.id}` ? { status: 200, data: product } : { status: 404 },
  )
}

/** The value written next to a term of the product details. */
function detailOf(term: string) {
  return screen.getByText(term, { selector: 'dt' }).nextElementSibling?.textContent
}

function backLink() {
  return screen.getByRole('link', { name: 'Back to results' })
}

async function waitForProduct(name: string) {
  return screen.findByRole('heading', { level: 1, name })
}

describe('ProductDetailPage', () => {
  describe('details', () => {
    it('shows the name, price and description of the product, in the page and in the browser tab', async () => {
      mockProduct(DESK_LAMP)
      renderApp('/products/5')

      expect(await waitForProduct('Desk lamp')).toBeInTheDocument()
      expect(screen.getByText('$39.90')).toBeInTheDocument()
      expect(screen.getByText(/Warm light\./)).toBeInTheDocument()
      expect(document.title).toBe('Desk lamp | Blossom')
    })

    it('shows the category, type, stock and weight of a physical product in stock', async () => {
      mockProduct(DESK_LAMP)
      renderApp('/products/5')
      await waitForProduct('Desk lamp')

      expect(detailOf('Category')).toBe('Home')
      expect(detailOf('Type')).toBe('Physical product')
      expect(detailOf('Availability')).toBe('12 in stock')
      expect(detailOf('Weight')).toBe('1.5 kg')
    })

    it('shows that a physical product with no stock is out of stock, and leaves out its weight', async () => {
      mockProduct(OAK_TABLE)
      renderApp('/products/8')
      await waitForProduct('Oak table')

      expect(detailOf('Availability')).toBe('Out of stock')
      expect(screen.queryByText('Weight', { selector: 'dt' })).not.toBeInTheDocument()
    })

    it('shows that a single unit is left', async () => {
      mockProduct({ ...DESK_LAMP, stock: 1 })
      renderApp('/products/5')
      await waitForProduct('Desk lamp')

      expect(detailOf('Availability')).toBe('1 in stock')
    })

    it.each([
      [1.5, '1.5 kg'],
      [1.2345, '1.235 kg'],
    ])('shows a weight of %s kilograms as %j', async (weight, expected) => {
      mockProduct({ ...DESK_LAMP, weight })
      renderApp('/products/5')
      await waitForProduct('Desk lamp')

      expect(detailOf('Weight')).toBe(expected)
    })

    it('shows a digital product with its category, and neither availability nor weight', async () => {
      mockProduct(FIELD_GUIDE)
      renderApp('/products/9')
      await waitForProduct('Field guide')

      expect(detailOf('Category')).toBe('Books')
      expect(detailOf('Type')).toBe('Digital product')
      expect(screen.queryByText('Availability', { selector: 'dt' })).not.toBeInTheDocument()
      expect(screen.queryByText('Weight', { selector: 'dt' })).not.toBeInTheDocument()
    })

    it('asks the API for the product of the address, with no parameters', async () => {
      const requests = mockProduct(DESK_LAMP)
      renderApp('/products/5')
      await waitForProduct('Desk lamp')

      expect(requests).toStrictEqual([{ method: 'GET', url: '/products/5', body: undefined, authorization: undefined }])
    })
  })

  describe('not found', () => {
    it('shows the not found page when the API answers 404', async () => {
      mockProduct(DESK_LAMP)
      renderApp('/products/404')

      expect(await screen.findByRole('heading', { name: 'Product not found' })).toBeInTheDocument()
      expect(screen.getByText(NOT_FOUND_TEXT)).toBeInTheDocument()
      expect(document.title).toBe('Product not found | Blossom')
    })

    it.each(['abc', '0', '01', '1.5', '-1', '1e3', '9007199254740992'])(
      'does not ask the API for the id %j and shows the not found page',
      async (id) => {
        const requests = mockProduct(DESK_LAMP)
        renderApp(`/products/${id}`)

        expect(await screen.findByRole('heading', { name: 'Product not found' })).toBeInTheDocument()
        expect(requests).toHaveLength(0)
      },
    )

    it('asks the API for the largest id that is a safe whole number', async () => {
      const requests = mockApi(() => ({ status: 404 }))
      renderApp('/products/9007199254740991')

      expect(await screen.findByRole('heading', { name: 'Product not found' })).toBeInTheDocument()
      expect(requests.map(({ url }) => url)).toStrictEqual(['/products/9007199254740991'])
    })
  })

  describe('loading and errors', () => {
    it('shows a spinner until the product arrives', async () => {
      const answer = deferred<Reply>()
      const requests = mockApi(() => answer.promise)
      renderApp('/products/5')

      // The page is loaded lazily, and the router shows its own spinner until then: the request marks the page's one.
      await waitFor(() => expect(requests).toHaveLength(1))
      expect(screen.getByRole('progressbar', { name: 'Loading' })).toBeInTheDocument()

      answer.resolve({ status: 200, data: DESK_LAMP })
      await waitForProduct('Desk lamp')
      expect(screen.queryByRole('progressbar', { name: 'Loading' })).not.toBeInTheDocument()
    })

    it('does not show the previous product while another one loads', async () => {
      const next = deferred<Reply>()
      const requests = mockApi((request) =>
        request.url === '/products/5' ? { status: 200, data: DESK_LAMP } : next.promise,
      )
      const router = renderApp('/products/5')
      await waitForProduct('Desk lamp')

      await act(async () => {
        await router.navigate('/products/8')
      })

      expect(requests.map(({ url }) => url)).toStrictEqual(['/products/5', '/products/8'])
      expect(screen.queryByRole('heading', { name: 'Desk lamp' })).not.toBeInTheDocument()
      expect(screen.getByRole('progressbar', { name: 'Loading' })).toBeInTheDocument()

      next.resolve({ status: 200, data: OAK_TABLE })
      expect(await waitForProduct('Oak table')).toBeInTheDocument()
    })

    it.each<[string, Reply, string]>([
      ['there is no connection', 'network-error', 'Cannot reach the server. Check your connection and try again.'],
      ['the server fails', { status: 500 }, 'The server is not available right now. Please try again later.'],
    ])('shows an alert with a button to try again when %s', async (_name, reply, message) => {
      mockApi(() => reply)
      renderApp('/products/5')

      expect(await screen.findByRole('alert')).toHaveTextContent(message)
      expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument()
    })

    it('loads the product again with the Try again button', async () => {
      let attempts = 0
      const requests = mockApi(() => {
        attempts += 1
        return attempts === 1 ? { status: 500 } : { status: 200, data: DESK_LAMP }
      })
      renderApp('/products/5')
      const user = userEvent.setup()
      await screen.findByRole('alert')

      await user.click(screen.getByRole('button', { name: 'Try again' }))

      await waitForProduct('Desk lamp')
      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
      expect(requests.map(({ url }) => url)).toStrictEqual(['/products/5', '/products/5'])
    })
  })

  describe('back to the results', () => {
    it('returns to the results with the same filters and page', async () => {
      const requests = mockApi((request) =>
        request.url === '/products/5'
          ? { status: 200, data: DESK_LAMP }
          : { status: 200, data: productPage([DESK_LAMP], { totalElements: 30, totalPages: 3 }) },
      )
      const router = renderApp('/?name=desk%20lamp&page=2')
      const user = userEvent.setup()
      await user.click(await screen.findByRole('link', { name: /Desk lamp/ }))
      await waitForProduct('Desk lamp')

      expect(backLink()).toHaveAttribute('href', '/?name=desk+lamp&page=2')
      await user.click(backLink())

      await waitFor(() => expect(router.state.location.search).toBe('?name=desk+lamp&page=2'))
      expect(await screen.findByRole('link', { name: /Desk lamp/ })).toBeInTheDocument()
      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ name: 'desk lamp', page: 1, size: 12 }))
    })

    it('leads to the whole catalog when the product was opened directly', async () => {
      mockProduct(DESK_LAMP)
      const router = renderApp('/products/5')
      const user = userEvent.setup()
      await waitForProduct('Desk lamp')

      expect(backLink()).toHaveAttribute('href', '/')
      await user.click(backLink())

      expect(await screen.findByRole('heading', { name: 'Products' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/')
    })

    it.each<[string, unknown]>([
      ['a number', { search: 42 }],
      ['an object', { search: { page: 2 } }],
      ['a text', 'name=lamp'],
      ['nothing', null],
    ])('leads to the whole catalog when the history state holds %s', async (_name, state) => {
      mockProduct(DESK_LAMP)
      const router = renderApp('/products/5')
      await waitForProduct('Desk lamp')

      await act(async () => {
        await router.navigate('/products/5', { state })
      })

      expect(screen.getByRole('heading', { level: 1, name: 'Desk lamp' })).toBeInTheDocument()
      expect(backLink()).toHaveAttribute('href', '/')
    })
  })

  describe('access', () => {
    it('shows a product to a visitor without a session, with no token and with the log in link', async () => {
      const requests = mockProduct(DESK_LAMP)
      renderApp('/products/5')
      await waitForProduct('Desk lamp')

      expect(requests[0].authorization).toBeUndefined()
      expect(screen.getByRole('link', { name: 'Log in' })).toBeInTheDocument()
    })

    it('sends no token to the product, even when a customer is logged in', async () => {
      saveSession(makeSession({ user: ANA }))
      const requests = mockProduct(DESK_LAMP)
      renderApp('/products/5')
      await waitForProduct('Desk lamp')

      expect(requests[0].authorization).toBeUndefined()
      expect(within(screen.getByRole('banner')).getByRole('link', { name: ANA.name })).toBeInTheDocument()
    })
  })
})
