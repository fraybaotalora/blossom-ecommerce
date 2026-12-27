// The query string of the catalog is the only place where the filters and the page are kept.

import { parsePage } from '../../shared/api/page.ts'
import { CATEGORIES, type Category } from './api/productsApi.ts'
import { isValidName, isValidPrice, isValidRange } from './validation.ts'

/** Empty text means that the filter is not applied. */
export interface ProductFilters {
  name: string
  category: Category | ''
  minPrice: string
  maxPrice: string
}

export interface ProductSearch extends ProductFilters {
  /** One-based. */
  page: number
}

export const NO_FILTERS: ProductFilters = { name: '', category: '', minPrice: '', maxPrice: '' }

/** Anyone can type an address, so what is not valid is ignored. */
export function parseSearch(queryString: string): ProductSearch {
  const params = new URLSearchParams(queryString)
  const text = (key: string) => params.get(key)?.trim() ?? ''

  const name = text('name')
  const category = CATEGORIES.find((value) => value === text('category')) ?? ''
  let minPrice = isValidPrice(text('minPrice')) ? text('minPrice') : ''
  let maxPrice = isValidPrice(text('maxPrice')) ? text('maxPrice') : ''
  // There is no telling which end of a reversed range is the wrong one.
  if (!isValidRange(minPrice, maxPrice)) {
    minPrice = ''
    maxPrice = ''
  }

  return {
    name: isValidName(name) ? name : '',
    category,
    minPrice,
    maxPrice,
    page: parsePage(params.get('page')),
  }
}

/** The query string of a search, without the default values: "" or "?name=...". */
export function toSearchString({ page, ...filters }: ProductSearch): string {
  const params = new URLSearchParams(Object.entries(filters).filter(([, value]) => value !== ''))
  if (page > 1) {
    params.set('page', String(page))
  }
  const query = params.toString()
  return query && `?${query}`
}
