import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    include: ['thorg-vscode-shared-ts/src/**/*.test.ts'],
    environment: 'node',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['thorg-vscode-shared-ts/src/**/*.ts'],
      exclude: [
        'thorg-vscode-shared-ts/src/**/*.test.ts',
        'thorg-vscode-shared-ts/src/**/*.integtest.ts', // Also exclude integ tests from unit test coverage
        'thorg-vscode-shared-ts/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(), // Make sure we're using the workspace root
  resolve: {
    alias: {
      // Resolve @thorg/core-shared to its dist output
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/dist/index.js'),
    },
  },
});
