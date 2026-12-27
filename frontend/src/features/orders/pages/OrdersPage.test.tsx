import { act, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { saveSession } from '../../../shared/session/sessionStore.ts'
import { deferred, mockApi, type Reply } from '../../../test/api.ts'
import { ADMIN, makeSession } from '../../../test/fixtures.ts'
import { ORDER, orderPage } from '../../../test/orders.ts'
import { renderApp } from '../../../test/renderApp.tsx'

function openOrders(path = '/orders') {
  saveSession(makeSession())
  return renderApp(path)
}

describe('OrdersPage', () => {
  it('asks for the first page of my orders with the token', async () => {
    const requests = mockApi(() => ({ status: 200, data: orderPage([ORDER]) }))
    openOrders()
    await screen.findByRole('heading', { name: 'Order #31' })

    expect(requests).toStrictEqual([
      {
        method: 'GET',
        url: '/orders/me',
        body: undefined,
        authorization: 'Bearer token-a',
        params: { page: 0, size: 10 },
      },
    ])
    expect(document.title).toBe('My orders | Blossom')
  })

  it('shows the date, the products as they were bought and the total', async () => {
    mockApi(() => ({ status: 200, data: orderPage([ORDER]) }))
    openOrders()

    const products = within(await screen.findByRole('list', { name: 'Products of order 31' })).getAllByRole('listitem')
    expect(products.map((product) => product.textContent)).toStrictEqual([
      'Desk lamp 2 × $39.90$79.80',
      'Field guide 1 × $12.00$12.00',
    ])
    expect(screen.getByText('Total: $91.80')).toBeInTheDocument()
    expect(screen.getByText(/December 2\d, 2026/)).toHaveAttribute('datetime', ORDER.createdAt)
  })

  it('invites to browse the products when there are no orders', async () => {
    mockApi(() => ({ status: 200, data: orderPage([]) }))
    openOrders()

    expect(await screen.findByText('You have not placed any orders yet.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Browse products' })).toHaveAttribute('href', '/')
  })

  it('leads from a page beyond the last one to the first', async () => {
    mockApi(() => ({ status: 200, data: orderPage([], { totalElements: 3, totalPages: 1 }) }))
    openOrders('/orders?page=9')

    expect(await screen.findByText('There are no orders on this page.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Go to the first page' })).toHaveAttribute('href', '/orders')
  })

  it('moves between pages through their links', async () => {
    const requests = mockApi(({ params }) => ({
      status: 200,
      data: orderPage([{ ...ORDER, id: params?.page === 1 ? 20 : 31 }], { totalElements: 12, totalPages: 2 }),
    }))
    openOrders()
    await screen.findByRole('heading', { name: 'Order #31' })

    await userEvent.setup().click(screen.getByRole('link', { name: 'Go to page 2' }))

    expect(await screen.findByRole('heading', { name: 'Order #20' })).toBeInTheDocument()
    expect(requests.at(-1)?.params).toStrictEqual({ page: 1, size: 10 })
    expect(screen.getByRole('link', { name: 'Go to page 1' })).toHaveAttribute('href', '/orders')
  })

  it('offers to try again when the orders cannot be loaded', async () => {
    let attempts = 0
    mockApi(() => {
      attempts += 1
      return attempts === 1 ? 'network-error' : { status: 200, data: orderPage([ORDER]) }
    })
    openOrders()
    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach the server.')

    await userEvent.setup().click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByRole('heading', { name: 'Order #31' })).toBeInTheDocument()
  })

  it('drops the orders of a user when another one logs in', async () => {
    const other = deferred<Reply>()
    const requests = mockApi(({ authorization }) =>
      authorization === 'Bearer token-a' ? { status: 200, data: orderPage([ORDER]) } : other.promise,
    )
    openOrders()
    await screen.findByRole('heading', { name: 'Order #31' })

    act(() => saveSession(makeSession({ user: ADMIN, token: 'token-b' })))

    expect(screen.queryByRole('heading', { name: 'Order #31' })).not.toBeInTheDocument()
    await waitFor(() => expect(requests.at(-1)?.authorization).toBe('Bearer token-b'))
    other.resolve({ status: 200, data: orderPage([]) })
    expect(await screen.findByText('You have not placed any orders yet.')).toBeInTheDocument()
  })

  it.each([null, { placedOrderId: '31' }])('announces no purchase when the history state holds %j', async (state) => {
    mockApi(() => ({ status: 200, data: orderPage([ORDER]) }))
    const router = openOrders('/account')
    await screen.findByRole('heading', { name: 'My account' })

    await act(async () => {
      await router.navigate('/orders', { state })
    })

    expect(await screen.findByRole('heading', { name: 'Order #31' })).toBeInTheDocument()
    expect(screen.queryByText(/has been placed/)).not.toBeInTheDocument()
  })

  it('leads a visitor to log in', async () => {
    const requests = mockApi(() => ({ status: 200, data: orderPage([ORDER]) }))
    renderApp('/orders')

    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument()
    expect(requests).toHaveLength(0)
  })

  it.each([
    ['the app bar', 'My orders'],
    ['the account page', 'View my orders'],
  ])('is reached from %s', async (_name, link) => {
    mockApi(() => ({ status: 200, data: orderPage([ORDER]) }))
    openOrders('/account')
    await screen.findByRole('heading', { name: 'My account' })

    expect(screen.getByRole('link', { name: link })).toHaveAttribute('href', '/orders')
  })
})
