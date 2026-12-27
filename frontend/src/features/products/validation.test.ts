import { describe, expect, it } from 'vitest'
import { isValidName, isValidPrice, isValidRange, nameRules, priceRule } from './validation.ts'

const PRICE_MESSAGE = 'Enter a price of zero or more, with up to 2 decimals'

describe('isValidPrice', () => {
  it.each(['0', '0.5', '10', '9999999999.99', '9999999999'])('accepts %s', (price) => {
    expect(isValidPrice(price)).toBe(true)
  })

  it.each(['', ' 5', '5 ', '5.', '.5', '1e3', '1.234', '-0', '12345678901'])('rejects %j', (price) => {
    expect(isValidPrice(price)).toBe(false)
  })
})

describe('isValidRange', () => {
  it.each([
    ['', '5'],
    ['50', ''],
    ['abc', '5'],
  ])('accepts a range with a missing or invalid end: %j to %j', (min, max) => {
    expect(isValidRange(min, max)).toBe(true)
  })

  it('accepts an end that is equal to the other one', () => {
    expect(isValidRange('10', '10')).toBe(true)
  })

  it('rejects a maximum that is lower than the minimum', () => {
    expect(isValidRange('10.01', '10')).toBe(false)
  })
})

describe('isValidName', () => {
  it('accepts an empty name, which means that the filter is not applied', () => {
    expect(isValidName('')).toBe(true)
  })

  it('rejects a name with a null character', () => {
    expect(isValidName('desk\0lamp')).toBe(false)
  })
})

describe('nameRules', () => {
  it('measures the name without the spaces around it', () => {
    expect(nameRules.validate(` ${'a'.repeat(200)} `)).toBe(true)
  })

  it('rejects a name of 201 characters once the spaces are removed', () => {
    expect(nameRules.validate(`${'a'.repeat(201)}   `)).toBe('Use at most 200 characters')
  })
})

describe('priceRule', () => {
  it.each(['', '   '])('accepts %j, which means that the price is not applied', (price) => {
    expect(priceRule(price)).toBe(true)
  })

  it('accepts a valid price with spaces around it', () => {
    expect(priceRule(' 5.25 ')).toBe(true)
  })

  it.each(['abc', '-1', '1.234'])('rejects %j with the message for prices', (price) => {
    expect(priceRule(price)).toBe(PRICE_MESSAGE)
  })
})
