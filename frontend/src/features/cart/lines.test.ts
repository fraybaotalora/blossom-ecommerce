import { describe, expect, it } from 'vitest'
import { DESK_LAMP, FIELD_GUIDE, OAK_TABLE } from '../../test/products.ts'
import { maxQuantity, toLines, totalOf } from './lines.ts'

describe('maxQuantity', () => {
  it.each([
    ['the stock of a physical product', DESK_LAMP, 12],
    ['the limit of an order, for a large stock', { ...DESK_LAMP, stock: 5000 }, 1000],
    ['the limit of an order, for a digital product', FIELD_GUIDE, 1000],
  ])('is %s', (_name, product, max) => {
    expect(maxQuantity(product)).toBe(max)
  })
})

describe('toLines', () => {
  it.each([
    ['as many units as there are', DESK_LAMP, 12, undefined],
    ['more units than there are', DESK_LAMP, 13, 'Only 12 in stock. Reduce the quantity to continue.'],
    ['a product that is sold out', OAK_TABLE, 1, 'Out of stock. Remove it to continue.'],
    ['a digital product', FIELD_GUIDE, 1000, undefined],
  ])('checks %s', (_name, product, quantity, problem) => {
    expect(toLines([{ productId: product.id, quantity }], [OAK_TABLE, DESK_LAMP, FIELD_GUIDE])).toStrictEqual([
      { productId: product.id, quantity, product, problem },
    ])
  })

  it('keeps the line of a product that no longer exists, with its problem', () => {
    expect(toLines([{ productId: 99, quantity: 1 }], [DESK_LAMP])).toStrictEqual([
      {
        productId: 99,
        quantity: 1,
        product: undefined,
        problem: 'This product is no longer available. Remove it to continue.',
      },
    ])
  })
})

describe('totalOf', () => {
  it('adds up exactly, without the products that no longer exist', () => {
    const items = [5, 9, 99].map((productId) => ({ productId, quantity: 3 }))
    const products = [
      { ...DESK_LAMP, price: 0.1 },
      { ...FIELD_GUIDE, price: 19.99 },
    ]

    // With plain decimals this would be 60.269999999999996.
    expect(totalOf(toLines(items, products))).toBe(60.27)
  })
})
