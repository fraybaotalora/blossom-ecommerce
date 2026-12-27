import { render, screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import { App } from './App.tsx'

test('shows the home page', async () => {
  render(<App />)

  expect(await screen.findByRole('heading', { name: 'Welcome to Blossom' })).toBeDefined()
})
