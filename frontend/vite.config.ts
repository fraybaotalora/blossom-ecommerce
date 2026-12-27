import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// The browser only talks to Vite, which forwards /api to the backend, so there is no CORS to set up.
const apiProxyTarget = process.env.API_PROXY_TARGET ?? 'http://localhost:8080'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': apiProxyTarget },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
    coverage: {
      // Every source file counts, including those that no test loads.
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/test/**', 'src/**/*.test.{ts,tsx}'],
      // Sonar reads the lcov report from the repository root.
      reporter: ['text', 'html', ['lcovonly', { projectRoot: '..' }]],
      thresholds: { lines: 80 },
    },
  },
})
