import type { Product } from '../features/products/api/productsApi.ts'
import type { Page } from '../shared/api/page.ts'

/** In stock, with a weight. */
export const DESK_LAMP = {
  id: 5,
  name: 'Desk lamp',
  description: 'Warm light.\nAdjustable arm.',
  category: 'HOME',
  price: 39.9,
  type: 'PHYSICAL',
  stock: 12,
  weight: 1.5,
} satisfies Product

/** Out of stock, without a weight. */
export const OAK_TABLE = {
  id: 8,
  name: 'Oak table',
  description: 'Solid oak.',
  category: 'HOME',
  price: 1234.5,
  type: 'PHYSICAL',
  stock: 0,
} satisfies Product

/** Digital: it has neither stock nor weight. */
export const FIELD_GUIDE = {
  id: 9,
  name: 'Field guide',
  description: 'A guide to birds.',
  category: 'BOOKS',
  price: 12,
  type: 'DIGITAL',
} satisfies Product

/** A page of the catalog as the backend sends it. The default is the only page, with every product in it. */
export function productPage(
  content: Product[],
  { totalElements = content.length, totalPages = content.length > 0 ? 1 : 0 } = {},
): Page<Product> {
  return { content, page: 0, size: 12, totalElements, totalPages }
}
