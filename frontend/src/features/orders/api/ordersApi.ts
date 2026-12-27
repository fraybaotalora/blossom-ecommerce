import { apiClient } from '../../../shared/api/client.ts'
import type { Page } from '../../../shared/api/page.ts'

export const ORDERS_PAGE_SIZE = 10

/** The name and the price are those of the moment of the purchase. */
export interface OrderItem {
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  subtotal: number
}

export interface Order {
  id: number
  /** ISO 8601, in UTC. */
  createdAt: string
  items: OrderItem[]
  total: number
}

/** Sending the same purchase again with the same key returns the same order, and buys nothing. */
export async function createOrder(items: Pick<OrderItem, 'productId' | 'quantity'>[], idempotencyKey: string) {
  const response = await apiClient.post<Order>('/orders', { items }, { headers: { 'Idempotency-Key': idempotencyKey } })
  return response.data
}

/** The orders of the logged-in user, newest first. Pages count from 1. */
export async function getMyOrders(page: number, signal: AbortSignal) {
  const response = await apiClient.get<Page<Order>>('/orders/me', {
    params: { page: page - 1, size: ORDERS_PAGE_SIZE },
    signal,
  })
  return response.data
}
