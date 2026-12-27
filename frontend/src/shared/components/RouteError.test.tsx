import { render, screen } from '@testing-library/react'
import { createMemoryRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { RouteError } from './RouteError.tsx'

function BrokenPage(): never {
  throw new Error('technical detail')
}

describe('RouteError', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('replaces a page that fails to render, without showing the technical detail', async () => {
    // React and React Router log the error, which is expected here.
    const log = vi.spyOn(console, 'error').mockImplementation(() => {})
    const router = createMemoryRouter([{ path: '/', Component: BrokenPage, ErrorBoundary: RouteError }])

    render(<RouterProvider router={router} />)

    expect(await screen.findByRole('alert')).toHaveTextContent('Something went wrong while showing this page.')
    expect(screen.getByRole('button', { name: 'Reload the page' })).toBeInTheDocument()
    expect(screen.queryByText(/technical detail/)).not.toBeInTheDocument()
    expect(log).toHaveBeenCalled()
  })
})
