import { toApiError } from '../../../shared/api/apiError.ts'
import { apiClient } from '../../../shared/api/client.ts'
import type { Page } from '../../../shared/api/page.ts'
import type { ProductSearch } from '../search.ts'

export const PAGE_SIZE = 12

export const CATEGORIES = ['ELECTRONICS', 'BOOKS', 'CLOTHING', 'HOME', 'SOFTWARE'] as const

export type Category = (typeof CATEGORIES)[number]

interface ProductData {
  name: string
  description: string
  category: Category
  price: number
}

/** Only physical products have stock and, optionally, a weight in kilograms. */
interface PhysicalData {
  type: 'PHYSICAL'
  stock: number
  weight?: number
}

/** The download address of a digital product is left out, because public answers do not include it. */
export type Product = { id: number } & ProductData & (PhysicalData | { type: 'DIGITAL' })

export type NewProduct = ProductData & (PhysicalData | { type: 'DIGITAL'; downloadUrl: string })

export async function getProducts({ page, ...filters }: ProductSearch, signal: AbortSignal) {
  const response = await apiClient.get<Page<Product>>('/products', {
    params: {
      // An empty filter is left out of the request.
      name: filters.name || undefined,
      category: filters.category || undefined,
      minPrice: filters.minPrice || undefined,
      maxPrice: filters.maxPrice || undefined,
      // The address counts pages from 1 and the API from 0.
      page: page - 1,
      size: PAGE_SIZE,
    },
    signal,
  })
  return response.data
}

export async function getProduct(id: number, signal: AbortSignal) {
  const response = await apiClient.get<Product>(`/products/${id}`, { signal })
  return response.data
}

/** The products with these ids, without those that no longer exist. */
export async function getExistingProducts(ids: number[], signal: AbortSignal) {
  const products = await Promise.all(
    ids.map(async (id) => {
      try {
        return await getProduct(id, signal)
      } catch (error) {
        if (toApiError(error).status === 404) {
          return undefined
        }
        throw error
      }
    }),
  )
  return products.filter((product) => product !== undefined)
}

export async function createProduct(product: NewProduct) {
  const response = await apiClient.post<Product>('/products', product)
  return response.data
}
