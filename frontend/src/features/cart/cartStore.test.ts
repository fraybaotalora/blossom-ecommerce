import { describe, expect, it, vi } from 'vitest'
import {
  clearBoughtCart,
  clearCart,
  EMPTY_CART,
  getCart,
  MAX_PRODUCTS,
  setQuantity,
  setUnconfirmed,
  subscribeToCart,
} from './cartStore.ts'

const KEY = 'blossom.cart'
const UUID = /^[\da-f]{8}-[\da-f]{4}-4[\da-f]{3}-[89ab][\da-f]{3}-[\da-f]{12}$/

describe('cartStore', () => {
  describe('quantities', () => {
    it('adds, changes and removes products, keeping their order', () => {
      setQuantity(5, 1)
      setQuantity(8, 2)
      setQuantity(5, 3)
      expect(getCart().items).toStrictEqual([
        { productId: 5, quantity: 3 },
        { productId: 8, quantity: 2 },
      ])

      setQuantity(5, 0)

      expect(getCart().items).toStrictEqual([{ productId: 8, quantity: 2 }])
    })

    it('stores nothing once the last product is removed', () => {
      setQuantity(5, 1)

      setQuantity(5, 0)

      expect(localStorage.getItem(KEY)).toBeNull()
      expect(getCart()).toBe(EMPTY_CART)
    })

    it('buys at most 1000 units of a product', () => {
      setQuantity(5, 1001)

      expect(getCart().items).toStrictEqual([{ productId: 5, quantity: 1000 }])
    })

    it('holds at most 50 products, whose quantities can still change', () => {
      for (let id = 1; id <= MAX_PRODUCTS + 1; id += 1) {
        setQuantity(id, 1)
      }
      setQuantity(1, 9)

      expect(getCart().items).toHaveLength(50)
      expect(getCart().items[0]).toStrictEqual({ productId: 1, quantity: 9 })
    })
  })

  describe('purchase key', () => {
    it('is a UUID that is new after every change', () => {
      const keys = [1, 2, 1].map((quantity) => {
        setQuantity(5, quantity)
        return getCart().key
      })

      expect(new Set(keys).size).toBe(3)
      expect(keys[0]).toMatch(UUID)
    })

    it('stays the same when an attempt is recorded', () => {
      setQuantity(5, 1)
      const { key } = getCart()

      setUnconfirmed(key, true)

      expect(getCart()).toStrictEqual({ items: [{ productId: 5, quantity: 1 }], key, unconfirmed: true })
    })

    it('forgets the unconfirmed attempt when the cart changes', () => {
      setQuantity(5, 1)
      setUnconfirmed(getCart().key, true)

      setQuantity(5, 2)

      expect(getCart().unconfirmed).toBe(false)
    })

    it('leaves alone a cart that changed since it was sent', () => {
      setQuantity(5, 1)
      const sent = getCart().key
      setQuantity(5, 2)
      const current = getCart()

      setUnconfirmed(sent, true)
      clearBoughtCart(sent)

      expect(getCart()).toBe(current)
    })

    it('empties the cart that was bought', () => {
      setQuantity(5, 1)

      clearBoughtCart(getCart().key)

      expect(getCart()).toBe(EMPTY_CART)
    })
  })

  describe('stored value', () => {
    const item = { productId: 5, quantity: 1 }
    const valid = { items: [item], key: 'k', unconfirmed: false }

    it('is read back', () => {
      localStorage.setItem(KEY, JSON.stringify(valid))

      expect(getCart()).toStrictEqual(valid)
    })

    it.each([
      ['not JSON', '{'],
      ['null', 'null'],
      ['without key', JSON.stringify({ ...valid, key: undefined })],
      ['without the mark of the attempt', JSON.stringify({ ...valid, unconfirmed: undefined })],
      ['without a list', JSON.stringify({ ...valid, items: 'x' })],
      ['an item that is null', JSON.stringify({ ...valid, items: [null] })],
      ['a quantity of zero', JSON.stringify({ ...valid, items: [{ ...item, quantity: 0 }] })],
      ['a quantity over the limit', JSON.stringify({ ...valid, items: [{ ...item, quantity: 1001 }] })],
      ['a quantity with decimals', JSON.stringify({ ...valid, items: [{ ...item, quantity: 1.5 }] })],
      ['an id that is text', JSON.stringify({ ...valid, items: [{ ...item, productId: '5' }] })],
      ['a repeated product', JSON.stringify({ ...valid, items: [item, item] })],
      [
        'too many products',
        JSON.stringify({ ...valid, items: Array.from({ length: 51 }, (_, i) => ({ productId: i + 1, quantity: 1 })) }),
      ],
    ])('is an empty cart when it is %s', (_name, stored) => {
      localStorage.setItem(KEY, stored)

      expect(getCart()).toBe(EMPTY_CART)
    })
  })

  it('tells its listeners about changes here and in other tabs, until they unsubscribe', () => {
    const listener = vi.fn()
    const unsubscribe = subscribeToCart(listener)

    setQuantity(5, 1)
    expect(listener).toHaveBeenCalledTimes(1)
    window.dispatchEvent(new StorageEvent('storage'))
    expect(listener).toHaveBeenCalledTimes(2)

    unsubscribe()
    clearCart()
    window.dispatchEvent(new StorageEvent('storage'))
    expect(listener).toHaveBeenCalledTimes(2)
  })
})
