import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    include: ['thorg-core-ts/src/**/*.test.ts'],
    environment: 'node',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['thorg-core-ts/src/**/*.ts'],
      exclude: [
        'thorg-core-ts/src/**/*.test.ts',
        'thorg-core-ts/src/**/*.integtest.ts',
        'thorg-core-ts/src/**/*.loadtest.ts',
        'thorg-core-ts/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(), // Make sure we're using the workspace root
  resolve: {
    alias: {
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/src'),
    },
  },
  ssr: {
    noExternal: ['execa', 'unicorn-magic', 'npm-run-path'],
  },
});
