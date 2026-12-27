/** One page of results, as the backend sends it. */
export interface Page<T> {
  content: T[]
  /** Zero-based. */
  page: number
  size: number
  totalElements: number
  totalPages: number
}

// The last page that the backend accepts.
const MAX_PAGE = 21_474_837

/** The one-based page of an address. Anyone can type one, so what is not valid is the first page. */
export function parsePage(text: string | null): number {
  const page = /^[1-9]\d*$/.test(text?.trim() ?? '') ? Number(text) : 1
  return page <= MAX_PAGE ? page : 1
}
