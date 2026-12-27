import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { CATALOG_REQUEST, deferred, mockApi, type ApiHandler, type Reply } from '../../../test/api.ts'
import { ANA, makeSession } from '../../../test/fixtures.ts'
import { renderApp } from '../../../test/renderApp.tsx'
import { DESK_LAMP, FIELD_GUIDE, OAK_TABLE, productPage } from '../../../test/products.ts'
import { saveSession } from '../../../shared/session/sessionStore.ts'
import type { Page } from '../../../shared/api/page.ts'
import type { Product } from '../api/productsApi.ts'

const PRICE_ERROR = 'Enter a price of zero or more, with up to 2 decimals'
const RANGE_ERROR = 'Must not be less than the minimum price'
const NAME_ERROR = 'Use at most 200 characters'

/** The answer to every catalog request. */
function catalogWith(page: Page<Product>): ApiHandler {
  return () => ({ status: 200, data: page })
}

function form() {
  return screen.getByRole('form', { name: 'Filter products' })
}

function nameField() {
  return within(form()).getByRole('searchbox', { name: 'Name' })
}

function categoryField() {
  return within(form()).getByRole('combobox', { name: 'Category' })
}

function priceField(label: string) {
  return within(form()).getByRole('textbox', { name: label })
}

function searchButton() {
  return within(form()).getByRole('button', { name: 'Search' })
}

function clearButton() {
  return within(form()).getByRole('button', { name: 'Clear filters' })
}

/** The line that says how many products there are. */
function summary() {
  return screen.getByRole('status')
}

/** The results, which are the container of the summary. */
function resultsRegion() {
  const region = screen.getByRole('status').parentElement
  if (!region) {
    throw new Error('The summary has no container')
  }
  return region
}

function productLink(name: string) {
  return screen.getByRole('link', { name: new RegExp(name) })
}

async function waitForProducts(name: string) {
  return screen.findByRole('link', { name: new RegExp(name) })
}

describe('CatalogPage', () => {
  describe('request to the API', () => {
    it('asks for the first page of twelve products, without any filter', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      await waitForProducts(DESK_LAMP.name)

      expect(requests).toStrictEqual([CATALOG_REQUEST])
    })

    it('sets the page title', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      await waitForProducts(DESK_LAMP.name)

      expect(document.title).toBe('Products | Blossom')
    })

    it('counts the pages from zero, so that page 3 of the address is page 2 of the API', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/?name=desk%20lamp&page=3')
      await waitForProducts(DESK_LAMP.name)

      expect(requests[0].params).toStrictEqual({ name: 'desk lamp', page: 2, size: 12 })
    })

    it('leaves out the filters that are empty', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/?name=&minPrice=&category=HOME')
      await waitForProducts(DESK_LAMP.name)

      expect(requests[0].params).toStrictEqual({ category: 'HOME', page: 0, size: 12 })
    })

    it('sends the prices as they are written in the address', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/?minPrice=10&maxPrice=99.50')
      await waitForProducts(DESK_LAMP.name)

      expect(requests[0].params).toStrictEqual({ minPrice: '10', maxPrice: '99.50', page: 0, size: 12 })
    })

    it('sends no token, even when a customer is logged in', async () => {
      saveSession(makeSession({ user: ANA }))
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      await waitForProducts(DESK_LAMP.name)

      expect(requests[0].authorization).toBeUndefined()
    })

    it('shows the catalog to a visitor without a session, with the log in link', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')

      expect(await waitForProducts(DESK_LAMP.name)).toBeInTheDocument()
      expect(screen.getByRole('link', { name: 'Log in' })).toBeInTheDocument()
    })
  })

  describe('results', () => {
    it.each([
      ['in stock', DESK_LAMP, 'Home', '$39.90', 'In stock'],
      ['out of stock', OAK_TABLE, 'Home', '$1,234.50', 'Out of stock'],
      ['digital', FIELD_GUIDE, 'Books', '$12.00', 'Digital product'],
    ])('shows a product that is %s on its card', async (_kind, product, category, price, status) => {
      mockApi(catalogWith(productPage([product])))
      renderApp('/')

      const card = await waitForProducts(product.name)
      expect(within(card).getByRole('heading', { level: 2, name: product.name })).toBeInTheDocument()
      expect(within(card).getByText(category)).toBeInTheDocument()
      expect(within(card).getByText(price)).toBeInTheDocument()
      expect(within(card).getByText(status)).toBeInTheDocument()
    })

    it('links each card to the detail of its product', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP, FIELD_GUIDE])))
      renderApp('/')

      expect(await waitForProducts(DESK_LAMP.name)).toHaveAttribute('href', '/products/5')
      expect(productLink(FIELD_GUIDE.name)).toHaveAttribute('href', '/products/9')
    })

    it.each<[number, Product[], number, string]>([
      [0, [], 0, '0 products'],
      [1, [DESK_LAMP], 1, '1 product'],
      [15, [DESK_LAMP, OAK_TABLE], 2, '15 products'],
    ])('announces the total of %i products in the summary', async (total, content, totalPages, announcement) => {
      mockApi(catalogWith(productPage(content, { totalElements: total, totalPages })))
      renderApp('/')

      await waitFor(() => expect(summary().textContent).toBe(announcement))
    })

    it('says that there are no products yet, without a button to clear the filters', async () => {
      mockApi(catalogWith(productPage([])))
      renderApp('/')

      expect(await screen.findByText('There are no products yet.')).toBeInTheDocument()
      expect(screen.getAllByRole('button', { name: 'Clear filters' })).toHaveLength(1)
    })

    it('says that no product matches the filters, and clears them from the button', async () => {
      mockApi(catalogWith(productPage([])))
      const router = renderApp('/?name=chair')
      const user = userEvent.setup()

      expect(await screen.findByText('No products match these filters.')).toBeInTheDocument()
      await user.click(within(resultsRegion()).getByRole('button', { name: 'Clear filters' }))

      await waitFor(() => expect(router.state.location.search).toBe(''))
      expect(nameField()).toHaveValue('')
    })

    it('says that the page has no products when it is beyond the last one, and links to the first page', async () => {
      mockApi(catalogWith(productPage([], { totalElements: 15, totalPages: 2 })))
      renderApp('/?name=desk%20lamp&page=9')

      expect(await screen.findByText('There are no products on this page.')).toBeInTheDocument()
      expect(screen.getByRole('link', { name: 'Go to the first page' })).toHaveAttribute('href', '/?name=desk+lamp')
    })

    it('shows no page links when there is only one page', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      await waitForProducts(DESK_LAMP.name)

      expect(screen.queryByRole('navigation', { name: 'pagination navigation' })).not.toBeInTheDocument()
    })

    it('links to each page with the filters of the address', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP], { totalElements: 30, totalPages: 3 })))
      renderApp('/?name=lamp')
      await waitForProducts(DESK_LAMP.name)
      const pages = within(screen.getByRole('navigation', { name: 'pagination navigation' }))

      expect(pages.getByRole('link', { name: 'Go to page 2' })).toHaveAttribute('href', '/?name=lamp&page=2')
      expect(pages.getByRole('link', { name: 'Go to page 3' })).toHaveAttribute('href', '/?name=lamp&page=3')
      expect(pages.getByRole('link', { name: 'page 1' })).toHaveAttribute('href', '/?name=lamp')
    })

    it('moves to the next page through its link, keeping the filters', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP], { totalElements: 30, totalPages: 3 })))
      const router = renderApp('/?name=lamp')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.click(screen.getByRole('link', { name: 'Go to next page' }))

      await waitFor(() => expect(router.state.location.search).toBe('?name=lamp&page=2'))
      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ name: 'lamp', page: 1, size: 12 }))
    })
  })

  describe('filters', () => {
    it.each([
      ['Name', 'desk lamp', '?name=desk+lamp', { name: 'desk lamp', page: 0, size: 12 }],
      ['Minimum price', '10', '?minPrice=10', { minPrice: '10', page: 0, size: 12 }],
      ['Maximum price', '99.5', '?maxPrice=99.5', { maxPrice: '99.5', page: 0, size: 12 }],
    ])('applies the %s filter to the address and goes back to the first page', async (label, value, search, params) => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP], { totalElements: 30, totalPages: 3 })))
      const router = renderApp('/?page=3')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(within(form()).getByLabelText(label), value)
      await user.click(searchButton())

      await waitFor(() => expect(router.state.location.search).toBe(search))
      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual(params))
    })

    it('applies the category filter to the address and goes back to the first page', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/?page=2')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.selectOptions(categoryField(), 'HOME')
      await user.click(searchButton())

      await waitFor(() => expect(router.state.location.search).toBe('?category=HOME'))
      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ category: 'HOME', page: 0, size: 12 }))
    })

    it('applies all the filters together, in the address and in the request', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/?page=4')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(within(form()).getByLabelText('Name'), 'desk lamp')
      await user.selectOptions(categoryField(), 'HOME')
      await user.type(priceField('Minimum price'), '10')
      await user.type(priceField('Maximum price'), '99.5')
      await user.click(searchButton())

      await waitFor(() =>
        expect(router.state.location.search).toBe('?name=desk+lamp&category=HOME&minPrice=10&maxPrice=99.5'),
      )
      await waitFor(() =>
        expect(requests.at(-1)?.params).toStrictEqual({
          name: 'desk lamp',
          category: 'HOME',
          minPrice: '10',
          maxPrice: '99.5',
          page: 0,
          size: 12,
        }),
      )
    })

    it('removes the spaces around the name and the prices before searching', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(nameField(), '  lamp  ')
      await user.type(priceField('Minimum price'), ' 10 ')
      await user.click(searchButton())

      await waitFor(() => expect(router.state.location.search).toBe('?name=lamp&minPrice=10'))
    })

    it('does not add a history entry when the same search is sent again', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)
      await user.type(nameField(), 'lamp')
      await user.click(searchButton())
      // The request shows that the page already knows its new address.
      await waitFor(() => expect(requests.at(-1)?.params).toMatchObject({ name: 'lamp' }))

      await user.click(searchButton())
      await waitFor(() => expect(router.state.historyAction).toBe('REPLACE'))
      expect(router.state.location.search).toBe('?name=lamp')
      await act(async () => {
        await router.navigate(-1)
      })

      expect(router.state.location.search).toBe('')
    })

    it('does not send a request while the filters are being typed', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(nameField(), 'desk lamp')
      await user.type(priceField('Minimum price'), '10')

      expect(requests).toHaveLength(1)
      expect(router.state.location.search).toBe('')
    })

    it('shows the filters that are in the address', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/?name=desk%20lamp&category=HOME&minPrice=10&maxPrice=99.5&page=2')
      await waitForProducts(DESK_LAMP.name)

      expect(nameField()).toHaveValue('desk lamp')
      expect(categoryField()).toHaveValue('HOME')
      expect(priceField('Minimum price')).toHaveValue('10')
      expect(priceField('Maximum price')).toHaveValue('99.5')
    })

    it('follows a new address, typed by hand or reached with back and forward', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)
      await user.type(nameField(), 'lamp')
      await user.click(searchButton())
      await waitFor(() => expect(router.state.location.search).toBe('?name=lamp'))

      await act(async () => {
        await router.navigate(-1)
      })
      expect(nameField()).toHaveValue('')

      await act(async () => {
        await router.navigate(1)
      })
      expect(nameField()).toHaveValue('lamp')
      await act(async () => {
        await router.navigate('/?name=chair')
      })
      expect(nameField()).toHaveValue('chair')
      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ name: 'chair', page: 0, size: 12 }))
    })

    it('clears the filters, including the text typed and not applied, and shows the whole catalog', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/?name=lamp&page=2')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)
      await user.clear(nameField())
      await user.type(nameField(), 'chair')

      await user.click(clearButton())

      await waitFor(() => expect(router.state.location.search).toBe(''))
      expect(nameField()).toHaveValue('')
      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ page: 0, size: 12 }))
    })

    it('clears a text that was typed and never applied, when no filter is applied', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)
      await user.type(nameField(), 'chair')

      await user.click(clearButton())

      expect(nameField()).toHaveValue('')
    })

    it('ignores the invalid values in the address and applies the valid ones', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/?name=%20&minPrice=abc&maxPrice=5&category=FOOD')
      await waitForProducts(DESK_LAMP.name)

      expect(nameField()).toHaveValue('')
      expect(priceField('Minimum price')).toHaveValue('')
      expect(priceField('Maximum price')).toHaveValue('5')
      expect(categoryField()).toHaveValue('')
    })

    it('ignores a reversed price range in the address', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/?minPrice=50&maxPrice=5')
      await waitForProducts(DESK_LAMP.name)

      expect(priceField('Minimum price')).toHaveValue('')
      expect(priceField('Maximum price')).toHaveValue('')
      expect(requests[0].params).toStrictEqual({ page: 0, size: 12 })
    })
  })

  describe('validation before searching', () => {
    it.each([
      ['Minimum price', '-1'],
      ['Minimum price', '1.234'],
      ['Maximum price', 'abc'],
      ['Maximum price', '12345678901'],
    ])('marks %s %j as invalid, explains it, and does not send a request', async (label, value) => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      const router = renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(priceField(label), value)
      await user.click(searchButton())

      await waitFor(() => expect(priceField(label)).toHaveAttribute('aria-invalid', 'true'))
      expect(priceField(label)).toHaveAccessibleDescription(PRICE_ERROR)
      expect(requests).toHaveLength(1)
      expect(router.state.location.search).toBe('')
    })

    it.each([
      ['Minimum price', '0', { minPrice: '0', page: 0, size: 12 }],
      ['Maximum price', '9999999999.99', { maxPrice: '9999999999.99', page: 0, size: 12 }],
    ])('accepts the price limit %s in %s', async (label, value, params) => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(priceField(label), value)
      await user.click(searchButton())

      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual(params))
    })

    it('rejects a maximum price lower than the minimum on the maximum field, without a request', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(priceField('Minimum price'), '50')
      await user.type(priceField('Maximum price'), '5')
      await user.click(searchButton())

      await waitFor(() => expect(priceField('Maximum price')).toHaveAttribute('aria-invalid', 'true'))
      expect(priceField('Maximum price')).toHaveAccessibleDescription(RANGE_ERROR)
      expect(priceField('Minimum price')).toHaveAttribute('aria-invalid', 'false')
      expect(requests).toHaveLength(1)
    })

    it('accepts a range whose ends are equal', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.type(priceField('Minimum price'), '10')
      await user.type(priceField('Maximum price'), '10')
      await user.click(searchButton())

      await waitFor(() =>
        expect(requests.at(-1)?.params).toStrictEqual({ minPrice: '10', maxPrice: '10', page: 0, size: 12 }),
      )
    })

    it('clears the error of the maximum when the minimum is corrected', async () => {
      mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)
      await user.type(priceField('Minimum price'), '50')
      await user.type(priceField('Maximum price'), '5')
      await user.click(searchButton())
      await waitFor(() => expect(priceField('Maximum price')).toHaveAccessibleDescription(RANGE_ERROR))

      await user.clear(priceField('Minimum price'))
      await user.type(priceField('Minimum price'), '1')

      await waitFor(() => expect(priceField('Maximum price')).not.toHaveAccessibleDescription())
      expect(priceField('Maximum price')).toHaveAttribute('aria-invalid', 'false')
    })

    it('accepts a name of 200 characters', async () => {
      const name = 'a'.repeat(200)
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.click(nameField())
      await user.paste(name)
      await user.click(searchButton())

      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ name, page: 0, size: 12 }))
    })

    it('rejects a name of 201 characters on the name field, without a request', async () => {
      const requests = mockApi(catalogWith(productPage([DESK_LAMP])))
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.click(nameField())
      await user.paste('a'.repeat(201))
      await user.click(searchButton())

      await waitFor(() => expect(nameField()).toHaveAttribute('aria-invalid', 'true'))
      expect(nameField()).toHaveAccessibleDescription(NAME_ERROR)
      expect(requests).toHaveLength(1)
    })

    it('shows the errors that the server sends on their fields, and keeps what was typed', async () => {
      const requests = mockApi(() => ({
        status: 400,
        data: {
          detail: 'Validation failed',
          errors: [
            { field: 'name', message: 'Name contains characters that are not allowed' },
            { field: 'maxPrice', message: 'Maximum price is too high' },
          ],
        },
      }))
      renderApp('/')
      const user = userEvent.setup()
      await screen.findByRole('heading', { name: 'Products' })
      await user.type(nameField(), 'lamp')
      await user.type(priceField('Maximum price'), '5')
      await user.click(searchButton())

      // From here on, the errors are those of the search, not those of the first load.
      await waitFor(() => expect(requests).toHaveLength(2))
      await waitFor(() => expect(nameField()).toHaveAttribute('aria-invalid', 'true'))
      expect(nameField()).toHaveAccessibleDescription('Name contains characters that are not allowed')
      expect(priceField('Maximum price')).toHaveAccessibleDescription('Maximum price is too high')
      expect(nameField()).toHaveValue('lamp')
    })
  })

  describe('loading and errors', () => {
    it('shows a spinner and the loading announcement while the first page loads', async () => {
      const answer = deferred<Reply>()
      mockApi(() => answer.promise)
      renderApp('/')

      expect(screen.getByRole('progressbar', { name: 'Loading' })).toBeInTheDocument()
      expect(summary()).toHaveTextContent('Loading products…')

      answer.resolve({ status: 200, data: productPage([DESK_LAMP]) })
      await waitForProducts(DESK_LAMP.name)
      expect(screen.queryByRole('progressbar', { name: 'Loading' })).not.toBeInTheDocument()
    })

    it.each<[string, Reply, string]>([
      ['there is no connection', 'network-error', 'Cannot reach the server. Check your connection and try again.'],
      ['the server fails', { status: 500 }, 'The server is not available right now. Please try again later.'],
      ['the request is refused', { status: 400 }, 'The request could not be completed.'],
    ])('shows an alert with a button to try again when %s', async (_name, reply, message) => {
      mockApi(() => reply)
      renderApp('/')

      expect(await screen.findByRole('alert')).toHaveTextContent(message)
      expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument()
    })

    it('loads the products again with the Try again button', async () => {
      let attempts = 0
      const requests = mockApi(() => {
        attempts += 1
        return attempts === 1 ? { status: 500 } : { status: 200, data: productPage([DESK_LAMP]) }
      })
      renderApp('/')
      const user = userEvent.setup()
      await screen.findByRole('alert')

      await user.click(screen.getByRole('button', { name: 'Try again' }))

      await waitForProducts(DESK_LAMP.name)
      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
      expect(requests).toStrictEqual([CATALOG_REQUEST, CATALOG_REQUEST])
    })

    it('keeps the previous products on screen while the next page loads, and marks the results as busy', async () => {
      const nextPage = deferred<Reply>()
      const requests = mockApi((request) =>
        request.params?.page === 1
          ? nextPage.promise
          : { status: 200, data: productPage([DESK_LAMP], { totalElements: 30, totalPages: 3 }) },
      )
      renderApp('/')
      const user = userEvent.setup()
      await waitForProducts(DESK_LAMP.name)

      await user.click(screen.getByRole('link', { name: 'Go to page 2' }))

      await waitFor(() => expect(requests.at(-1)?.params).toStrictEqual({ page: 1, size: 12 }))
      expect(productLink(DESK_LAMP.name)).toBeInTheDocument()
      expect(resultsRegion()).toHaveAttribute('aria-busy', 'true')
      expect(screen.getByRole('progressbar', { name: 'Updating results' })).toBeInTheDocument()

      nextPage.resolve({ status: 200, data: productPage([OAK_TABLE], { totalElements: 30, totalPages: 3 }) })
      await waitForProducts(OAK_TABLE.name)
      expect(resultsRegion()).toHaveAttribute('aria-busy', 'false')
      expect(screen.queryByRole('progressbar', { name: 'Updating results' })).not.toBeInTheDocument()
    })
  })
})
