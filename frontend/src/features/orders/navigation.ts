/** What the order history receives through the router state after a purchase. */
export interface PlacedOrderState {
  placedOrderId: number
}

/** It comes from the browser history, so it is checked. */
export function placedOrderId(state: unknown): number | undefined {
  const id = (state as Partial<PlacedOrderState> | null)?.placedOrderId
  return typeof id === 'number' ? id : undefined
}
