import { describe, expect, it } from 'vitest'
import { NO_FILTERS, parseSearch, toSearchString, type ProductSearch } from './search.ts'

const EVERYTHING: ProductSearch = {
  name: 'desk lamp',
  category: 'HOME',
  minPrice: '10',
  maxPrice: '99.5',
  page: 3,
}

describe('parseSearch', () => {
  it('returns no filters on the first page for an empty address', () => {
    expect(parseSearch('')).toStrictEqual({ ...NO_FILTERS, page: 1 })
  })

  it('reads every filter and the page from the address', () => {
    expect(parseSearch('?name=desk%20lamp&category=HOME&minPrice=10&maxPrice=99.5&page=3')).toStrictEqual(EVERYTHING)
  })

  it('removes the spaces around the name and the prices', () => {
    expect(parseSearch('?name=%20%20desk%20%20&minPrice=%2010%20&maxPrice=%2099.5%20')).toStrictEqual({
      ...NO_FILTERS,
      name: 'desk',
      minPrice: '10',
      maxPrice: '99.5',
      page: 1,
    })
  })

  it.each(['FOOD', 'home', ''])('ignores the category %j, which is not one of the catalog categories', (category) => {
    expect(parseSearch(`?category=${category}`).category).toBe('')
  })

  it.each(['-1', 'abc', '1.234', '12345678901', '.5'])('ignores the invalid price %j in both ends', (price) => {
    const search = parseSearch(`?minPrice=${price}&maxPrice=${price}`)

    expect(search.minPrice).toBe('')
    expect(search.maxPrice).toBe('')
  })

  it('keeps a valid end of the range when the other end is invalid', () => {
    expect(parseSearch('?minPrice=abc&maxPrice=5')).toMatchObject({ minPrice: '', maxPrice: '5' })
  })

  it.each(['0', '9999999999.99'])('keeps the price limit %s', (price) => {
    expect(parseSearch(`?minPrice=${price}`).minPrice).toBe(price)
  })

  it('drops both ends of a reversed range', () => {
    expect(parseSearch('?minPrice=50&maxPrice=5')).toMatchObject({ minPrice: '', maxPrice: '' })
  })

  it('compares the prices as numbers, so 10 is more than 9', () => {
    expect(parseSearch('?minPrice=10&maxPrice=9')).toMatchObject({ minPrice: '', maxPrice: '' })
  })

  it('keeps both ends when they are equal', () => {
    expect(parseSearch('?minPrice=10&maxPrice=10')).toMatchObject({ minPrice: '10', maxPrice: '10' })
  })

  it.each(['abc', '0', '-1', '1.5', '01', ''])('goes to the first page when the page is %j', (page) => {
    expect(parseSearch(`?page=${page}`).page).toBe(1)
  })

  it('accepts the last page the backend allows', () => {
    expect(parseSearch('?page=21474837').page).toBe(21_474_837)
  })

  it('goes to the first page beyond the last page the backend allows', () => {
    expect(parseSearch('?page=21474838').page).toBe(1)
  })

  it('keeps a name of 200 characters', () => {
    expect(parseSearch(`?name=${'a'.repeat(200)}`).name).toBe('a'.repeat(200))
  })

  it('ignores a name of 201 characters', () => {
    expect(parseSearch(`?name=${'a'.repeat(201)}`).name).toBe('')
  })

  it('ignores a name with a null character', () => {
    expect(parseSearch('?name=desk%00lamp').name).toBe('')
  })
})

describe('toSearchString', () => {
  it('is empty for the default search', () => {
    expect(toSearchString({ ...NO_FILTERS, page: 1 })).toBe('')
  })

  it('does not write the first page', () => {
    expect(toSearchString({ ...NO_FILTERS, page: 1, name: 'lamp' })).toBe('?name=lamp')
  })

  it('writes the page from the second one on', () => {
    expect(toSearchString({ ...NO_FILTERS, page: 2 })).toBe('?page=2')
  })

  it('writes every filter in order, with the page last', () => {
    expect(toSearchString(EVERYTHING)).toBe('?name=desk+lamp&category=HOME&minPrice=10&maxPrice=99.5&page=3')
  })

  it('encodes the characters that have a meaning in a query string', () => {
    expect(toSearchString({ ...NO_FILTERS, page: 1, name: 'a&b=c #1 100%' })).toBe('?name=a%26b%3Dc+%231+100%25')
  })

  it.each<[string, ProductSearch]>([
    ['every filter', EVERYTHING],
    ['only the page', { ...NO_FILTERS, page: 7 }],
    ['a name with special characters', { ...NO_FILTERS, page: 1, name: 'a&b=c #1 100%' }],
    ['the largest page', { ...NO_FILTERS, page: 21_474_837 }],
  ])('reads back %s as the same search', (_name, search) => {
    expect(parseSearch(toSearchString(search))).toStrictEqual(search)
  })
})
