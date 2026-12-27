import { describe, expect, it } from 'vitest'
import { loginNotice, redirectPath } from './navigation.ts'

describe('redirectPath', () => {
  it.each([
    ['a path inside the application', '/account', '/account'],
    ['a path with a query and a hash', '/account?tab=orders#top', '/account?tab=orders#top'],
    ['the home page', '/', '/'],
  ])('returns %s as it is', (_name, from, expected) => {
    expect(redirectPath({ from })).toBe(expected)
  })

  it.each([
    ['a protocol-relative address', '//evil.example'],
    ['a backslash address', '/\\evil.example'],
    ['an absolute address', 'https://evil.example/account'],
    ['a javascript: address', 'javascript:alert(1)'],
    ['a path without the leading slash', 'account'],
    ['an empty text', ''],
  ])('falls back to the home page for %s', (_name, from) => {
    expect(redirectPath({ from })).toBe('/')
  })

  it.each([
    ['no state', undefined],
    ['a null state', null],
    ['a state without a path', { notice: 'Hello' }],
    ['a path that is a number', { from: 42 }],
    ['a path that is an object', { from: { pathname: '/account' } }],
    ['a state that is a text', '/account'],
  ])('falls back to the home page for %s', (_name, state) => {
    expect(redirectPath(state)).toBe('/')
  })
})

describe('loginNotice', () => {
  it('returns the notice from the router state', () => {
    expect(loginNotice({ notice: 'Your account was created. Log in to continue.' })).toBe(
      'Your account was created. Log in to continue.',
    )
  })

  it.each([
    ['no state', undefined],
    ['a null state', null],
    ['a state without a notice', { from: '/account' }],
    ['a notice that is not text', { notice: ['Hello'] }],
  ])('returns undefined for %s', (_name, state) => {
    expect(loginNotice(state)).toBeUndefined()
  })
})
