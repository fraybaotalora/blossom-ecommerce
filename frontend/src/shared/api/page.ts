/** One page of results, as the backend sends it. */
export interface Page<T> {
  content: T[]
  /** Zero-based. */
  page: number
  size: number
  totalElements: number
  totalPages: number
}
