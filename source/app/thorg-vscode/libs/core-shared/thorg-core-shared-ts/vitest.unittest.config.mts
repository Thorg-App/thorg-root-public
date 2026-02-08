import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    include: ['libs/core-shared/thorg-core-shared-ts/src/**/*.test.ts'],
    environment: 'node',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['libs/core-shared/thorg-core-shared-ts/src/**/*.ts'],
      exclude: [
        'libs/core-shared/thorg-core-shared-ts/src/**/*.test.ts',
        'libs/core-shared/thorg-core-shared-ts/src/**/*.integtest.ts', // Also exclude integ tests from unit test coverage
        'libs/core-shared/thorg-core-shared-ts/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(), // Make sure we're using the workspace root
  resolve: {
    alias: {
      // Kotlin/JS module for cross-platform test vectors (NodeJS-free shared module)
      '@thorg/kotlin-core-shared': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.js'),
    },
  },
});
