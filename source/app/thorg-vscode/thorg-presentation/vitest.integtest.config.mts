import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    include: ['thorg-presentation/src/**/*.integtest.ts', 'thorg-presentation/src/**/*.integtest.tsx'],
    environment: 'jsdom',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['thorg-presentation/src/**/*.ts', 'thorg-presentation/src/**/*.tsx'],
      exclude: [
        'thorg-presentation/src/**/*.test.ts',
        'thorg-presentation/src/**/*.test.tsx',
        'thorg-presentation/src/**/*.integtest.ts',
        'thorg-presentation/src/**/*.integtest.tsx',
        'thorg-presentation/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(),
  resolve: {
    alias: {
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/src'),
    },
  },
});
