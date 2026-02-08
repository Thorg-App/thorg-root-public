import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    include: ['libs/core-shared/thorg-core-data-only-ts/src/**/*.integtest.ts'],
    environment: 'node',
    passWithNoTests: true,
  },
  root: process.cwd(),
});
