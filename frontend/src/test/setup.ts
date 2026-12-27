import '@testing-library/jest-dom/vitest'
import { cleanup, configure } from '@testing-library/react'
import { afterEach, vi } from 'vitest'
import { resetApi } from './api.ts'

// Pages are loaded lazily, so the first render after a cold start can take longer than the default 1 s.
configure({ asyncUtilTimeout: 3000 })

// jsdom does not scroll, and reports every attempt that the router makes.
window.scrollTo = () => {}

// Vitest globals are off, so Testing Library cannot clean up on its own.
afterEach(() => {
  cleanup()
  resetApi()
  vi.useRealTimers()
  localStorage.clear()
})
