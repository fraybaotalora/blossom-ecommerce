// What the form for a new product holds, its rules and the request it becomes.
// The rules are those of the backend, which has the last word.

import type { Category, NewProduct, Product } from './api/productsApi.ts'
import { isValidPrice } from './validation.ts'

/** Every field is text until it is sent. */
export interface NewProductForm {
  type: Product['type']
  name: string
  description: string
  category: Category | ''
  price: string
  stock: string
  weight: string
  downloadUrl: string
}

export const EMPTY_PRODUCT: NewProductForm = {
  type: 'PHYSICAL',
  name: '',
  description: '',
  category: '',
  price: '',
  stock: '',
  weight: '',
  downloadUrl: '',
}

// The largest whole number that the backend can store.
const MAX_STOCK = 2_147_483_647

const required = (value: string) => value.trim() !== '' || 'This field is required'

const atMost = (length: number) => (value: string) =>
  value.trim().length <= length || `Use at most ${length} characters`

export const rules = {
  name: { validate: { required, length: atMost(200) } },
  description: { validate: { required, length: atMost(2000) } },
  category: { validate: { required } },
  price: {
    validate: {
      required,
      price: (value: string) =>
        isValidPrice(value.trim()) || 'Enter a price of zero or more, with up to 2 decimals',
    },
  },
  stock: {
    validate: {
      required,
      stock: (value: string) =>
        (/^\d+$/.test(value.trim()) && Number(value) <= MAX_STOCK) || 'Enter a whole number, zero or more',
    },
  },
  weight: {
    validate: (value: string) =>
      /^(\d{1,7}(\.\d{1,3})?)?$/.test(value.trim()) || 'Enter a weight of zero or more, with up to 3 decimals',
  },
  downloadUrl: {
    validate: {
      required,
      length: atMost(2048),
      url: (value: string) => /^https?:\/\/[^\s/]\S*$/i.test(value.trim()) || 'Enter an http or https address',
    },
  },
}

/** Only for a form that meets the rules. Leaves out what does not apply to the type of product. */
export function toNewProduct(form: NewProductForm): NewProduct {
  const common = {
    name: form.name.trim(),
    description: form.description.trim(),
    category: form.category as Category,
    price: Number(form.price),
  }
  if (form.type === 'DIGITAL') {
    return { ...common, type: 'DIGITAL', downloadUrl: form.downloadUrl.trim() }
  }
  const weight = form.weight.trim()
  return { ...common, type: 'PHYSICAL', stock: Number(form.stock), ...(weight && { weight: Number(weight) }) }
}
