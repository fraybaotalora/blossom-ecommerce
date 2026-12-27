import type { Order } from '../features/orders/api/ordersApi.ts'
import type { Page } from '../shared/api/page.ts'

/** The order of two desk lamps and a field guide. */
export const ORDER = {
  id: 31,
  createdAt: '2026-12-26T17:54:28.642544Z',
  items: [
    { productId: 5, productName: 'Desk lamp', unitPrice: 39.9, quantity: 2, subtotal: 79.8 },
    { productId: 9, productName: 'Field guide', unitPrice: 12, quantity: 1, subtotal: 12 },
  ],
  total: 91.8,
} satisfies Order

/** A page of the history as the backend sends it. The default is the only page, with every order in it. */
export function orderPage(
  content: Order[],
  { totalElements = content.length, totalPages = content.length > 0 ? 1 : 0 } = {},
): Page<Order> {
  return { content, page: 0, size: 10, totalElements, totalPages }
}
