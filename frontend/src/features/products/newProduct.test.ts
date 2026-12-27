import { describe, expect, it } from 'vitest'
import { EMPTY_PRODUCT, rules, toNewProduct, type NewProductForm } from './newProduct.ts'

type Rule = (value: string) => true | string

/** The first message of the rules of a field, as the form shows it, or true if the value meets them all. */
function check(validate: Rule | Record<string, Rule>, value: string) {
  const all = typeof validate === 'function' ? [validate] : Object.values(validate)
  return all.map((rule) => rule(value)).find((result) => result !== true) ?? true
}

const REQUIRED = 'This field is required'
const STOCK_ERROR = 'Enter a whole number, zero or more'
const WEIGHT_ERROR = 'Enter a weight of zero or more, with up to 3 decimals'
const URL_ERROR = 'Enter an http or https address'

describe('rules of a new product', () => {
  it.each(['name', 'description', 'category', 'price', 'stock', 'downloadUrl'] as const)('requires %s', (field) => {
    expect(check(rules[field].validate, '  ')).toBe(REQUIRED)
  })

  it.each([
    ['name', 200],
    ['description', 2000],
  ] as const)('limits %s to %i characters, without the spaces around it', (field, limit) => {
    expect(check(rules[field].validate, ` ${'a'.repeat(limit)} `)).toBe(true)
    expect(check(rules[field].validate, 'a'.repeat(limit + 1))).toBe(`Use at most ${limit} characters`)
  })

  it.each([
    ['0', true],
    ['12.50', true],
    ['12.505', 'Enter a price of zero or more, with up to 2 decimals'],
    ['-1', 'Enter a price of zero or more, with up to 2 decimals'],
  ])('checks the price %j', (value, expected) => {
    expect(check(rules.price.validate, value)).toBe(expected)
  })

  it.each([
    ['0', true],
    [' 30 ', true],
    ['2147483647', true],
    ['2147483648', STOCK_ERROR],
    ['2.5', STOCK_ERROR],
    ['-1', STOCK_ERROR],
    ['1e3', STOCK_ERROR],
  ])('checks the stock %j', (value, expected) => {
    expect(check(rules.stock.validate, value)).toBe(expected)
  })

  it.each([
    ['', true],
    ['0.400', true],
    ['9999999.999', true],
    ['10000000', WEIGHT_ERROR],
    ['1.2345', WEIGHT_ERROR],
    ['heavy', WEIGHT_ERROR],
  ])('checks the weight %j, which is optional', (value, expected) => {
    expect(check(rules.weight.validate, value)).toBe(expected)
  })

  it.each([
    ['https://downloads.blossom.demo/guide.pdf', true],
    ['HTTP://localhost:9000/a', true],
    ['ftp://downloads.blossom.demo/guide.pdf', URL_ERROR],
    ['javascript:alert(1)', URL_ERROR],
    ['https://', URL_ERROR],
    ['https://downloads.blossom.demo/my guide.pdf', URL_ERROR],
    [`https://a.co/${'a'.repeat(2036)}`, 'Use at most 2048 characters'],
  ])('checks the download address %j', (value, expected) => {
    expect(check(rules.downloadUrl.validate, value)).toBe(expected)
  })
})

describe('toNewProduct', () => {
  const FILLED: NewProductForm = {
    type: 'PHYSICAL',
    name: ' Ceramic Mug ',
    description: ' 350 ml. ',
    category: 'HOME',
    price: ' 12.50 ',
    stock: '30',
    weight: '0.400',
    downloadUrl: ' https://downloads.blossom.demo/mug.pdf ',
  }

  it('sends the stock and weight of a physical product as numbers, and no download address', () => {
    expect(toNewProduct(FILLED)).toStrictEqual({
      type: 'PHYSICAL',
      name: 'Ceramic Mug',
      description: '350 ml.',
      category: 'HOME',
      price: 12.5,
      stock: 30,
      weight: 0.4,
    })
  })

  it('leaves out an empty weight, and keeps a weight and a stock of zero', () => {
    expect(toNewProduct({ ...FILLED, weight: ' ' })).not.toHaveProperty('weight')
    expect(toNewProduct({ ...FILLED, weight: '0', stock: '0' })).toMatchObject({ weight: 0, stock: 0 })
  })

  it('sends the download address of a digital product, and neither stock nor weight', () => {
    expect(toNewProduct({ ...FILLED, type: 'DIGITAL' })).toStrictEqual({
      type: 'DIGITAL',
      name: 'Ceramic Mug',
      description: '350 ml.',
      category: 'HOME',
      price: 12.5,
      downloadUrl: 'https://downloads.blossom.demo/mug.pdf',
    })
  })

  it('starts empty, as a physical product', () => {
    expect(EMPTY_PRODUCT).toMatchObject({ type: 'PHYSICAL', name: '', category: '', price: '' })
  })
})
