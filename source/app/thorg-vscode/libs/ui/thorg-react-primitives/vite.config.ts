import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  test: {
    globals: true,
    // Use happy-dom for fast DOM testing
    environment: 'happy-dom',
    setupFiles: ['./src/test/setup.ts'],
    // Exclude Playwright E2E tests from Vitest
    exclude: ['**/node_modules/**', '**/e2e/**'],
  },
})
