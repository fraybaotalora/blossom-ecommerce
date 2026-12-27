// The cart, kept in localStorage so that it survives reloads and is shared by all tabs.
// Only ids and quantities are kept: names, prices and stock are always read from the backend.

export interface CartItem {
  productId: number
  quantity: number
}

export interface Cart {
  items: CartItem[]
  /**
   * The Idempotency-Key of the purchase of exactly these items. It is new after every change, and
   * the same when the purchase is tried again, so that the backend never places it twice.
   */
  key: string
  /** The purchase was sent and no answer has arrived, so the order may have been placed. */
  unconfirmed: boolean
}

// The limits of the backend.
export const MAX_PRODUCTS = 50
export const MAX_QUANTITY = 1000

export const EMPTY_CART: Cart = { items: [], key: '', unconfirmed: false }

const STORAGE_KEY = 'blossom.cart'

const listeners = new Set<() => void>()

// React needs the same object back while nothing changes, so the parsed value is remembered.
let cachedJson: string | null = null
let cachedCart = EMPTY_CART

/** The stored cart, or an empty one if there is none or the stored value is not valid. */
export function getCart(): Cart {
  const json = localStorage.getItem(STORAGE_KEY)
  if (json !== cachedJson) {
    cachedJson = json
    cachedCart = parseCart(json)
  }
  return cachedCart
}

/** Sets how many units of a product to buy. Zero takes it out of the cart. */
export function setQuantity(productId: number, quantity: number) {
  const { items } = getCart()
  const item = { productId, quantity: Math.min(quantity, MAX_QUANTITY) }
  if (quantity <= 0) {
    saveItems(items.filter((other) => other.productId !== productId))
  } else if (items.some((other) => other.productId === productId)) {
    saveItems(items.map((other) => (other.productId === productId ? item : other)))
  } else if (items.length < MAX_PRODUCTS) {
    saveItems([...items, item])
  }
}

export function clearCart() {
  localStorage.removeItem(STORAGE_KEY)
  notify()
}

/** Ignored if the cart is no longer the one that was sent, as another tab may have changed it. */
export function setUnconfirmed(key: string, unconfirmed: boolean) {
  const cart = getCart()
  if (cart.key === key) {
    save({ ...cart, unconfirmed })
  }
}

/** Empties the cart after its purchase, unless it is no longer the one that was bought. */
export function clearBoughtCart(key: string) {
  if (getCart().key === key) {
    clearCart()
  }
}

/** Calls the listener when the cart may have changed. Returns the function that unsubscribes. */
export function subscribeToCart(listener: () => void) {
  listeners.add(listener)
  // Reports the changes made in other tabs.
  window.addEventListener('storage', listener)
  return () => {
    listeners.delete(listener)
    window.removeEventListener('storage', listener)
  }
}

function saveItems(items: CartItem[]) {
  if (items.length === 0) {
    clearCart()
  } else {
    save({ items, key: crypto.randomUUID(), unconfirmed: false })
  }
}

function save(cart: Cart) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(cart))
  notify()
}

function notify() {
  listeners.forEach((listener) => listener())
}

function parseCart(json: string | null): Cart {
  try {
    const value: unknown = JSON.parse(json ?? 'null')
    return isCart(value) ? value : EMPTY_CART
  } catch {
    return EMPTY_CART
  }
}

function isCart(value: unknown): value is Cart {
  const cart = value as Partial<Cart> | null
  return (
    typeof cart?.key === 'string' &&
    typeof cart.unconfirmed === 'boolean' &&
    Array.isArray(cart.items) &&
    cart.items.length <= MAX_PRODUCTS &&
    cart.items.every(isCartItem) &&
    new Set(cart.items.map(({ productId }) => productId)).size === cart.items.length
  )
}

function isCartItem(value: unknown): value is CartItem {
  const item = value as Partial<CartItem> | null
  return isWholeNumber(item?.productId, Number.MAX_SAFE_INTEGER) && isWholeNumber(item?.quantity, MAX_QUANTITY)
}

function isWholeNumber(value: unknown, max: number) {
  return Number.isInteger(value) && Number(value) >= 1 && Number(value) <= max
}
