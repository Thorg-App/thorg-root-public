import path from 'node:path'
import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // Ensure React resolves to a single instance across all file:-linked packages.
  // Without this, linked packages that have React as a dependency may resolve
  // to their own node_modules/react, causing "Multiple copies of react" errors.
  resolve: {
    alias: {
      // Resolve React from root node_modules to ensure single instance
      'react': path.resolve(__dirname, '../../../node_modules/react'),
      'react-dom': path.resolve(__dirname, '../../../node_modules/react-dom'),
    },
  },
  // Pre-bundle the CJS dependency so Vite converts it to ESM.
  // Without this, Vite serves CJS modules directly via /@fs/ causing
  // "does not provide an export named" errors.
  optimizeDeps: {
    include: ['@thorg/core-data-only'],
  },
  test: {
    globals: true,
    // Use happy-dom for fast DOM testing
    environment: 'happy-dom',
    setupFiles: ['./src/test/setup.ts'],
    // Exclude Playwright E2E tests from Vitest
    exclude: ['**/node_modules/**', '**/e2e/**'],
  },
})
