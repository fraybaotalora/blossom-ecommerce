import { describe, expect, it } from 'vitest'
import { parsePage } from './page.ts'

describe('parsePage', () => {
  it.each([
    ['3', 3],
    [' 3 ', 3],
    ['21474837', 21474837],
    ['21474838', 1],
    ['0', 1],
    ['-1', 1],
    ['1.5', 1],
    ['two', 1],
    [null, 1],
  ])('reads %j as page %i', (text, page) => {
    expect(parsePage(text)).toBe(page)
  })
})
