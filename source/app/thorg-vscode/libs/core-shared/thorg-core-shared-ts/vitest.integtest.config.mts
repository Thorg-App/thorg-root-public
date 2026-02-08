import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    include: ['libs/core-shared/thorg-core-shared-ts/src/**/*.integtest.ts'],
    environment: 'node',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['libs/core-shared/thorg-core-shared-ts/src/**/*.ts'],
      exclude: [
        'libs/core-shared/thorg-core-shared-ts/src/**/*.test.ts',
        'libs/core-shared/thorg-core-shared-ts/src/**/*.integtest.ts',
        'libs/core-shared/thorg-core-shared-ts/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(),
});
