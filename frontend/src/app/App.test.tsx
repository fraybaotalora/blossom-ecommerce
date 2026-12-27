import { render, screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import { mockApi, withEmptyCatalog } from '../test/api.ts'
import { App } from './App.tsx'

test('shows the home page', async () => {
  mockApi(withEmptyCatalog())

  render(<App />)

  expect(await screen.findByRole('heading', { name: 'Products' })).toBeDefined()
  // Waiting for the answer keeps the request inside the test.
  expect(await screen.findByText('There are no products yet.')).toBeDefined()
})
