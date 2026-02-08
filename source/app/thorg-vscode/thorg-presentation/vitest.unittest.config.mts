import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    // Include both .ts and .tsx test files within thorg-presentation/src
    include: ['thorg-presentation/src/**/*.test.ts', 'thorg-presentation/src/**/*.test.tsx'],
    // Use 'jsdom' environment for React component testing
    environment: 'jsdom',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      // Define coverage scope specific to thorg-presentation
      include: ['thorg-presentation/src/**/*.ts', 'thorg-presentation/src/**/*.tsx'],
      exclude: [
        'thorg-presentation/src/**/*.test.ts',
        'thorg-presentation/src/**/*.test.tsx',
        'thorg-presentation/src/**/*.d.ts',
      ],
    },
  },
  // Ensure Vitest runs from the workspace root context
  root: process.cwd(),
  // Add resolve configuration to correctly handle the thorg-core-ts imports
  resolve: {
    alias: {
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/src'),
      '@thorg/core-data-only': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-data-only-ts/src'),
      '@asgard/core-shared': path.resolve(process.cwd(), 'libs/core-shared/asgard-core-shared-ts/src'),
    },
  },
});
