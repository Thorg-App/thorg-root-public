import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    include: ['thorg-core-ts/src/**/*.loadtest.ts'],
    environment: 'node',
    // [Vitest File Parallelism](thorg://notes/6zzarmat5p9jdyncbzo9mc8l4)
    // @AnchorPoint("anchor_point.eJ2t3JhLOggfVHGUEwps0zDV.E")
    fileParallelism: false, // Enabled on Mac/Linux, disabled on Windows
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
  root: process.cwd(),
  resolve: {
    alias: {
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/src'),
    },
  },
  ssr: {
    noExternal: ['execa', 'unicorn-magic', 'npm-run-path'],
  },
});
