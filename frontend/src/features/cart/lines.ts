import type { Product } from '../products/api/productsApi.ts'
import { MAX_QUANTITY, type CartItem } from './cartStore.ts'

/** A product of the cart as it is now. */
export interface CartLine extends CartItem {
  /** Absent when the product was deleted. */
  product?: Product
  /** Why the line cannot be bought as it is. */
  problem?: string
}

/** The most units that can be bought. Digital products never run out. */
export function maxQuantity(product: Product) {
  return product.type === 'PHYSICAL' ? Math.min(product.stock, MAX_QUANTITY) : MAX_QUANTITY
}

export function toLines(items: CartItem[], products: Product[]): CartLine[] {
  return items.map((item) => {
    const product = products.find(({ id }) => id === item.productId)
    return { ...item, product, problem: problemOf(item, product) }
  })
}

function problemOf({ quantity }: CartItem, product: Product | undefined) {
  if (!product) {
    return 'This product is no longer available. Remove it to continue.'
  }
  const max = maxQuantity(product)
  if (max === 0) {
    return 'Out of stock. Remove it to continue.'
  }
  return quantity > max ? `Only ${max} in stock. Reduce the quantity to continue.` : undefined
}

/** Added up in cents, because sums of decimals are not exact. */
export function totalOf(lines: CartLine[]) {
  const cents = lines.reduce((sum, { product, quantity }) => sum + subtotalInCents(product, quantity), 0)
  return cents / 100
}

function subtotalInCents(product: Product | undefined, quantity: number) {
  return product ? Math.round(product.price * 100) * quantity : 0
}
