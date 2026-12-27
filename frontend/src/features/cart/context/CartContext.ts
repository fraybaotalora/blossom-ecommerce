import { createContext, useContext } from 'react'
import type { Cart } from '../cartStore.ts'

export interface CartState extends Cart {
  /** The units of all the products together. */
  count: number
  setQuantity: (productId: number, quantity: number) => void
  clear: () => void
}

export const CartContext = createContext<CartState | null>(null)

export function useCart(): CartState {
  const cart = useContext(CartContext)
  if (!cart) {
    throw new Error('useCart must be used inside CartProvider')
  }
  return cart
}
