import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    include: ['libs/core-shared/thorg-core-data-only-ts/src/**/*.test.ts'],
    environment: 'node',
    passWithNoTests: true,
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['libs/core-shared/thorg-core-data-only-ts/src/**/*.ts'],
      exclude: [
        'libs/core-shared/thorg-core-data-only-ts/src/**/*.test.ts',
        'libs/core-shared/thorg-core-data-only-ts/src/**/*.integtest.ts',
        'libs/core-shared/thorg-core-data-only-ts/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(),
});
