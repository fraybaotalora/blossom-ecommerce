import { useMemo, useSyncExternalStore, type ReactNode } from 'react'
import { clearCart, getCart, setQuantity, subscribeToCart } from '../cartStore.ts'
import { CartContext, type CartState } from './CartContext.ts'

export function CartProvider({ children }: { children: ReactNode }) {
  // Renders again whenever the stored cart changes, also from another tab.
  const cart = useSyncExternalStore(subscribeToCart, getCart)

  const state = useMemo<CartState>(
    () => ({
      ...cart,
      count: cart.items.reduce((total, { quantity }) => total + quantity, 0),
      setQuantity,
      clear: clearCart,
    }),
    [cart],
  )

  return <CartContext value={state}>{children}</CartContext>
}
