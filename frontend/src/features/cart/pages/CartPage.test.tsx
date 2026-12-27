import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { getSession, saveSession } from '../../../shared/session/sessionStore.ts'
import { deferred, mockApi, type RecordedRequest, type Reply } from '../../../test/api.ts'
import { loginBody, makeSession } from '../../../test/fixtures.ts'
import { ORDER, orderPage } from '../../../test/orders.ts'
import { DESK_LAMP, FIELD_GUIDE, OAK_TABLE, productPage } from '../../../test/products.ts'
import { renderApp } from '../../../test/renderApp.tsx'
import type { Product } from '../../products/api/productsApi.ts'
import { getCart, setQuantity } from '../cartStore.ts'

const UNCONFIRMED = /^We could not confirm whether your order was placed\./
const STOCK_ERROR = 'Not enough stock of "Desk lamp" (product 5). Units available: 1'

/** The backend: products by id, the catalog and the history. Purchases are answered by `onPurchase`. */
function mockShop(
  onPurchase: (attempt: number) => Reply | Promise<Reply> = () => ({ status: 201, data: ORDER }),
  products: () => Product[] = () => [DESK_LAMP, FIELD_GUIDE, OAK_TABLE],
) {
  let attempts = 0
  return mockApi(({ method, url }) => {
    if (method === 'POST' && url === '/orders') {
      attempts += 1
      return onPurchase(attempts)
    }
    if (url === '/auth/login') {
      return { status: 200, data: loginBody() }
    }
    if (url === '/orders/me') {
      return { status: 200, data: orderPage([ORDER]) }
    }
    if (url === '/products') {
      return { status: 200, data: productPage(products()) }
    }
    const product = products().find(({ id }) => url === `/products/${id}`)
    return product ? { status: 200, data: product } : { status: 404 }
  })
}

const purchasesIn = (requests: RecordedRequest[]) => requests.filter(({ method }) => method === 'POST')

const button = (name: string) => screen.getByRole('button', { name })
const orderButton = () => screen.findByRole('button', { name: 'Place order' })

function line(name: string) {
  return within(screen.getByRole('heading', { name }).closest('li')!)
}

/** Two desk lamps and a field guide, for a logged-in customer. */
async function openCart() {
  setQuantity(DESK_LAMP.id, 2)
  setQuantity(FIELD_GUIDE.id, 1)
  saveSession(makeSession())
  const router = renderApp('/cart')
  await orderButton()
  return { router, user: userEvent.setup() }
}

describe('adding to the cart', () => {
  it('adds a unit with each click, updates the app bar and leads to the cart', async () => {
    mockShop()
    renderApp('/products/5')
    const user = userEvent.setup()
    const add = await screen.findByRole('button', { name: 'Add to cart' })
    expect(screen.getByRole('link', { name: 'Cart, 0 units' })).toHaveAttribute('href', '/cart')

    await user.click(add)
    expect(screen.getByRole('link', { name: 'Cart, 1 unit' })).toBeInTheDocument()
    await user.click(add)

    expect(screen.getByRole('link', { name: 'Cart, 2 units' })).toBeInTheDocument()
    expect(screen.getByText('2 in your cart')).toBeInTheDocument()
    expect(getCart().items).toStrictEqual([{ productId: 5, quantity: 2 }])
    expect(screen.getByRole('link', { name: 'View cart' })).toHaveAttribute('href', '/cart')
  })

  it('does not add more units than there are', async () => {
    mockShop()
    setQuantity(5, 11)
    renderApp('/products/5')

    await userEvent.setup().click(await screen.findByRole('button', { name: 'Add to cart' }))

    expect(screen.getByText('12 in your cart, the most you can buy')).toBeInTheDocument()
    expect(button('Add to cart')).toBeDisabled()
  })

  it('does not add a product that is out of stock', async () => {
    mockShop()
    renderApp('/products/8')

    expect(await screen.findByRole('button', { name: 'Add to cart' })).toBeDisabled()
  })

  it('explains that a cart with 50 products is full', async () => {
    mockShop()
    Array.from({ length: 50 }, (_, index) => setQuantity(100 + index, 1))
    renderApp('/products/5')

    expect(await screen.findByText('Your cart is full: it holds up to 50 different products.')).toBeInTheDocument()
    expect(button('Add to cart')).toBeDisabled()
  })
})

describe('CartPage', () => {
  describe('contents', () => {
    it('says that the cart is empty, without asking the API', async () => {
      const requests = mockShop()
      renderApp('/cart')

      expect(await screen.findByText('Your cart is empty.')).toBeInTheDocument()
      expect(screen.getByRole('link', { name: 'Browse products' })).toHaveAttribute('href', '/')
      expect(requests).toHaveLength(0)
    })

    it('shows the current name, price and subtotal of each product, and the total', async () => {
      mockShop()
      await openCart()

      expect(line('Desk lamp').getByText('$39.90 each')).toBeInTheDocument()
      expect(line('Desk lamp').getByText('$79.80')).toBeInTheDocument()
      expect(line('Desk lamp').getByRole('link', { name: 'Desk lamp' })).toHaveAttribute('href', '/products/5')
      expect(line('Field guide').getByText('$12.00 each')).toBeInTheDocument()
      expect(screen.getByText('Total: $91.80')).toBeInTheDocument()
    })

    it('changes the quantities without asking for the products again', async () => {
      const requests = mockShop()
      const { user } = await openCart()

      await user.click(button('Increase the quantity of Desk lamp'))
      expect(screen.getByText('Total: $131.70')).toBeInTheDocument()
      await user.click(button('Decrease the quantity of Desk lamp'))
      await user.click(button('Decrease the quantity of Desk lamp'))

      expect(screen.getByText('Total: $51.90')).toBeInTheDocument()
      expect(line('Desk lamp').getByRole('status')).toHaveTextContent('1')
      expect(button('Decrease the quantity of Desk lamp')).toBeDisabled()
      expect(requests).toHaveLength(2)
    })

    it('removes a product, and shows the empty cart after the last one', async () => {
      mockShop()
      const { user } = await openCart()

      await user.click(button('Remove Desk lamp'))
      expect(screen.queryByRole('heading', { name: 'Desk lamp' })).not.toBeInTheDocument()
      expect(screen.getByText('Total: $12.00')).toBeInTheDocument()
      await user.click(button('Remove Field guide'))

      expect(screen.getByText('Your cart is empty.')).toBeInTheDocument()
    })

    it('empties the cart at once', async () => {
      mockShop()
      const { user } = await openCart()

      await user.click(button('Empty cart'))

      expect(screen.getByText('Your cart is empty.')).toBeInTheDocument()
      expect(getCart().items).toHaveLength(0)
    })

    it('waits for a product added in another tab, instead of taking it for a deleted one', async () => {
      const added = deferred<Reply>()
      mockApi(({ url }) => (url === '/products/8' ? added.promise : { status: 200, data: DESK_LAMP }))
      setQuantity(5, 1)
      saveSession(makeSession())
      renderApp('/cart')
      await orderButton()

      act(() => setQuantity(OAK_TABLE.id, 1))

      expect(screen.getByRole('progressbar', { name: 'Loading' })).toBeInTheDocument()
      expect(screen.queryByText(/no longer available/)).not.toBeInTheDocument()
      added.resolve({ status: 200, data: OAK_TABLE })
      expect(await screen.findByRole('heading', { name: 'Oak table' })).toBeInTheDocument()
    })

    it('offers to try again when the products cannot be loaded', async () => {
      let attempts = 0
      mockApi(() => {
        attempts += 1
        return attempts === 1 ? { status: 500 } : { status: 200, data: DESK_LAMP }
      })
      setQuantity(5, 1)
      renderApp('/cart')
      expect(await screen.findByRole('alert')).toHaveTextContent('The server is not available right now.')

      await userEvent.setup().click(button('Try again'))

      expect(await screen.findByRole('heading', { name: 'Desk lamp' })).toBeInTheDocument()
    })
  })

  describe('products that cannot be bought', () => {
    it('goes down to the units that are left with one click, and then it can be bought', async () => {
      mockShop()
      setQuantity(5, 40)
      saveSession(makeSession())
      renderApp('/cart')
      expect(await orderButton()).toBeDisabled()
      expect(screen.getByText('Only 12 in stock. Reduce the quantity to continue.')).toBeInTheDocument()

      await userEvent.setup().click(button('Decrease the quantity of Desk lamp'))

      expect(line('Desk lamp').getByRole('status')).toHaveTextContent('12')
      expect(button('Place order')).toBeEnabled()
      expect(button('Increase the quantity of Desk lamp')).toBeDisabled()
    })

    it.each([
      ['sold out', 8, 'Out of stock. Remove it to continue.', 'Remove Oak table'],
      ['deleted', 99, 'This product is no longer available. Remove it to continue.', 'Remove Product 99'],
    ])('asks to remove a product that is %s', async (_name, id, problem, removeLabel) => {
      mockShop()
      setQuantity(9, 1)
      setQuantity(id, 1)
      saveSession(makeSession())
      renderApp('/cart')
      expect(await orderButton()).toBeDisabled()
      expect(screen.getByText(problem)).toBeInTheDocument()

      await userEvent.setup().click(button(removeLabel))

      await waitFor(() => expect(button('Place order')).toBeEnabled())
      expect(screen.queryByText(problem)).not.toBeInTheDocument()
    })
  })

  describe('buying', () => {
    it('sends ids, quantities, token and key, empties the cart and shows the order', async () => {
      const requests = mockShop()
      const { router, user } = await openCart()
      const { key } = getCart()

      await user.click(button('Place order'))

      expect(await screen.findByText('Thank you! Order #31 has been placed.')).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/orders')
      expect(await screen.findByRole('heading', { name: 'Order #31' })).toBeInTheDocument()
      await waitFor(() => expect(getCart().items).toHaveLength(0))
      expect(purchasesIn(requests)).toStrictEqual([
        {
          method: 'POST',
          url: '/orders',
          body: {
            items: [
              { productId: 5, quantity: 2 },
              { productId: 9, quantity: 1 },
            ],
          },
          authorization: 'Bearer token-a',
          idempotencyKey: key,
        },
      ])
    })

    it('leads a visitor to log in, and back to the same cart', async () => {
      mockShop()
      setQuantity(5, 2)
      const router = renderApp('/cart')
      const user = userEvent.setup()

      await user.click(await screen.findByRole('link', { name: 'Log in to buy' }))
      await user.type(await screen.findByLabelText(/^Email/), 'ana@example.com')
      await user.type(screen.getByLabelText(/^Password/), 'correct-horse')
      await user.click(button('Log in'))

      expect(await orderButton()).toBeEnabled()
      expect(router.state.location.pathname).toBe('/cart')
      expect(getCart().items).toStrictEqual([{ productId: 5, quantity: 2 }])
    })

    it('blocks the cart while the order is being placed', async () => {
      const answer = deferred<Reply>()
      const requests = mockShop(() => answer.promise)
      const { user } = await openCart()

      await user.click(button('Place order'))

      expect(button('Place order')).toBeDisabled()
      expect(button('Remove Desk lamp')).toBeDisabled()
      expect(button('Increase the quantity of Desk lamp')).toBeDisabled()
      expect(button('Empty cart')).toBeDisabled()
      expect(screen.queryByText(UNCONFIRMED)).not.toBeInTheDocument()

      answer.resolve({ status: 201, data: ORDER })
      expect(await screen.findByText('Thank you! Order #31 has been placed.')).toBeInTheDocument()
      expect(purchasesIn(requests)).toHaveLength(1)
    })

    it('empties the cart, but stays on the page, of a customer who went elsewhere meanwhile', async () => {
      const answer = deferred<Reply>()
      mockShop(() => answer.promise)
      const { router, user } = await openCart()
      await user.click(button('Place order'))
      await user.click(screen.getByRole('link', { name: 'Blossom' }))
      await screen.findByRole('heading', { name: 'Products' })

      answer.resolve({ status: 201, data: ORDER })

      expect(await screen.findByRole('link', { name: 'Cart, 0 units' })).toBeInTheDocument()
      expect(router.state.location.pathname).toBe('/')
    })
  })

  describe('when the order is not placed', () => {
    it('explains the lack of stock and shows the units that are left now', async () => {
      let stock = 12
      mockShop(
        () => {
          stock = 1
          return { status: 409, data: { detail: STOCK_ERROR } }
        },
        () => [{ ...DESK_LAMP, stock }, FIELD_GUIDE],
      )
      const { user } = await openCart()

      await user.click(button('Place order'))

      expect(await screen.findByText('Only 1 in stock. Reduce the quantity to continue.')).toBeInTheDocument()
      expect(screen.getByRole('alert')).toHaveTextContent(STOCK_ERROR)
      expect(button('Place order')).toBeDisabled()

      await user.click(button('Decrease the quantity of Desk lamp'))

      expect(screen.queryByRole('alert')).not.toBeInTheDocument()
      expect(button('Place order')).toBeEnabled()
    })

    it.each<[string, Reply]>([
      ['no answer arrives', 'network-error'],
      ['the server fails', { status: 500 }],
    ])('tries again with the same key when %s', async (_name, reply) => {
      const requests = mockShop((attempt) => (attempt === 1 ? reply : { status: 201, data: ORDER }))
      const { user } = await openCart()
      await user.click(button('Place order'))
      expect(await screen.findByText(UNCONFIRMED)).toBeInTheDocument()

      await user.click(button('Place order'))

      expect(await screen.findByText('Thank you! Order #31 has been placed.')).toBeInTheDocument()
      const [first, second] = purchasesIn(requests)
      expect(first.idempotencyKey).toBeDefined()
      expect(second).toStrictEqual(first)
    })

    it('can still confirm the purchase of the last units after a reload', async () => {
      const requests = mockShop(undefined, () => [{ ...DESK_LAMP, stock: 0 }])
      localStorage.setItem(
        'blossom.cart',
        JSON.stringify({ items: [{ productId: 5, quantity: 2 }], key: 'sent-before', unconfirmed: true }),
      )
      saveSession(makeSession())
      renderApp('/cart')
      expect(await screen.findByText(UNCONFIRMED)).toBeInTheDocument()
      expect(screen.queryByText(/^Out of stock/)).not.toBeInTheDocument()

      await userEvent.setup().click(await orderButton())

      expect(await screen.findByText('Thank you! Order #31 has been placed.')).toBeInTheDocument()
      expect(purchasesIn(requests)[0].idempotencyKey).toBe('sent-before')
    })

    it('uses another key once the cart changes', async () => {
      const requests = mockShop((attempt) => (attempt === 1 ? 'network-error' : { status: 201, data: ORDER }))
      const { user } = await openCart()
      await user.click(button('Place order'))
      await screen.findByText(UNCONFIRMED)

      await user.click(button('Remove Field guide'))
      expect(screen.queryByText(UNCONFIRMED)).not.toBeInTheDocument()
      await waitFor(() => expect(button('Place order')).toBeEnabled())
      await user.click(button('Place order'))

      await screen.findByText('Thank you! Order #31 has been placed.')
      const [first, second] = purchasesIn(requests)
      expect(second.idempotencyKey).not.toBe(first.idempotencyKey)
    })

    it.each([false, true])(
      'keeps the cart and asks to log in when the session has ended (earlier attempt unconfirmed: %s)',
      async (unconfirmed) => {
        mockShop((attempt) => (unconfirmed && attempt === 1 ? 'network-error' : { status: 401 }))
        const { user } = await openCart()
        if (unconfirmed) {
          await user.click(button('Place order'))
          await screen.findByText(UNCONFIRMED)
        }

        await user.click(button('Place order'))

        expect(await screen.findByRole('link', { name: 'Log in to buy' })).toBeInTheDocument()
        expect(screen.getByText('Your session has ended. Please log in again.')).toBeInTheDocument()
        expect(getSession()).toBeNull()
        expect(getCart()).toMatchObject({ unconfirmed, items: [{ quantity: 2 }, { quantity: 1 }] })
      },
    )
  })

  it('is emptied by logging out', async () => {
    mockShop()
    const { user } = await openCart()

    await user.click(button('Log out'))

    expect(await screen.findByRole('link', { name: 'Cart, 0 units' })).toBeInTheDocument()
    expect(getCart().items).toHaveLength(0)
  })
})
