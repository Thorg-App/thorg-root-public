import path from 'node:path'
import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // Ensure React resolves to a single instance across all file:-linked packages.
  // Without this, linked packages (e.g., thorg-react-primitives) that have React
  // as a dependency may resolve to their own node_modules/react, causing
  // "Multiple copies of react" errors during tests.
  resolve: {
    alias: {
      'react': path.resolve(__dirname, 'node_modules/react'),
      'react-dom': path.resolve(__dirname, 'node_modules/react-dom'),
      // Resolve thorg-react-primitives to source so Vite processes CSS/JSX directly.
      // The dist/ is CJS (tsconfig.base "module": "CommonJS") and tsc doesn't copy CSS files,
      // so importing dist would fail on require("./Button.css") etc.
      'thorg_thorg-react-primitives': path.resolve(__dirname, '../thorg-react-primitives/src/index.ts'),
    },
  },
  // Pre-bundle CJS linked libraries so Vite converts them to ESM.
  // These are file:-linked CJS packages (compiled via tsconfig.base "module": "CommonJS").
  // Without this, Vite serves them directly via /@fs/ without CJS→ESM conversion,
  // causing "does not provide an export named" errors for named imports.
  optimizeDeps: {
    include: ['@asgard/core-shared', '@thorg/core-data-only'],
  },
  test: {
    globals: true,
    // Use happy-dom instead of jsdom to avoid ESM/CJS compatibility issues
    // with jsdom v27's html-encoding-sniffer -> @exodus/bytes dependency chain
    environment: 'happy-dom',
    setupFiles: ['./src/test/setup.ts'],
    // Exclude Playwright E2E tests from Vitest
    exclude: ['**/node_modules/**', '**/e2e/**'],
  },
})
