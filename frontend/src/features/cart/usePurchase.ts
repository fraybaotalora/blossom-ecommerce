import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router'
import { toApiError } from '../../shared/api/apiError.ts'
import { createOrder } from '../orders/api/ordersApi.ts'
import type { PlacedOrderState } from '../orders/navigation.ts'
import { clearBoughtCart, getCart, setUnconfirmed } from './cartStore.ts'

/**
 * Buys the cart and shows the order in the history. `onRejected` is called when the backend refuses
 * the order, because the products are not as they were shown.
 */
export function usePurchase(onRejected: () => void) {
  const navigate = useNavigate()
  const [submitting, setSubmitting] = useState(false)
  const [rejection, setRejection] = useState<{ key: string; message: string }>()
  const onScreen = useRef(false)

  useEffect(() => {
    onScreen.current = true
    return () => {
      onScreen.current = false
    }
  }, [])

  async function purchase() {
    const { items, key, unconfirmed } = getCart()
    setSubmitting(true)
    setRejection(undefined)
    // Stored before sending: if the page is closed now, the next visit knows that there was an attempt.
    setUnconfirmed(key, true)
    try {
      const { id } = await createOrder(items, key)
      // Whoever has gone to another page meanwhile is not taken away from it.
      if (onScreen.current) {
        const state: PlacedOrderState = { placedOrderId: id }
        await navigate('/orders', { state })
      }
      // Last, so that the empty cart is not seen on the way.
      clearBoughtCart(key)
    } catch (failure) {
      const { status, message } = toApiError(failure)
      // Without an answer, or with a server error, there is no telling whether the order was placed.
      if (status !== undefined && status < 500) {
        // A rejected token says nothing about an earlier attempt.
        setUnconfirmed(key, status === 401 && unconfirmed)
        setRejection({ key, message })
        if (status !== 401) {
          onRejected()
        }
      }
    } finally {
      setSubmitting(false)
    }
  }

  return { purchase, submitting, rejection }
}
