import { describe, expect, it } from 'vitest'
import { formatPrice } from './money.ts'

describe('formatPrice', () => {
  it.each([
    ['zero', 0, '$0.00'],
    ['whole dollars', 12, '$12.00'],
    ['one decimal', 39.9, '$39.90'],
    ['two decimals', 0.99, '$0.99'],
    ['thousands', 1234.5, '$1,234.50'],
    ['millions', 9_999_999.99, '$9,999,999.99'],
  ])('formats %s', (_name, amount, expected) => {
    expect(formatPrice(amount)).toBe(expected)
  })
})
