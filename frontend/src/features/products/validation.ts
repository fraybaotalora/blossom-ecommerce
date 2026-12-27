// The same rules as the backend, used both by the filter form and to read the address.

const MAX_NAME_LENGTH = 200
// Zero or more, up to 10 integer and 2 decimal digits.
const PRICE_PATTERN = /^\d{1,10}(\.\d{1,2})?$/

export const isValidName = (name: string) => name.length <= MAX_NAME_LENGTH && !name.includes('\0')

export const isValidPrice = (price: string) => PRICE_PATTERN.test(price)

/** Only compares two valid prices: with one missing there is no range to be wrong. */
export const isValidRange = (min: string, max: string) =>
  !isValidPrice(min) || !isValidPrice(max) || Number(min) <= Number(max)

export const nameRules = {
  validate: (value: string) => isValidName(value.trim()) || `Use at most ${MAX_NAME_LENGTH} characters`,
}

export const priceRule = (value: string) =>
  value.trim() === '' || isValidPrice(value.trim()) || 'Enter a price of zero or more, with up to 2 decimals'
