import { defineConfig } from 'vitest/config';
import * as path from 'path';

export default defineConfig({
  test: {
    include: ['src/**/*.test.ts'],
    exclude: ['src/**/*.vscode-test.ts', 'src/**/*.integtest.ts'],
    environment: 'node',
    setupFiles: ['./src/test-setup/vscode-vitest-setup.ts'],
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['src/**/*.ts'],
      exclude: ['src/**/*.test.ts', 'src/**/*.integtest.ts', 'src/**/*.vscode-test.ts', 'src/**/*.d.ts'],
    },
  },
  root: process.cwd(), // Make sure we're using the workspace root
  resolve: {
    alias: {
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/src'),
      '@thorg/core': path.resolve(process.cwd(), 'thorg-core-ts/src'),
      '@thorg/presentation': path.resolve(process.cwd(), 'thorg-presentation/src'),
      '@thorg/vscode-shared': path.resolve(process.cwd(), 'thorg-vscode-shared-ts/src'),
    },
  },
  ssr: {
    noExternal: ['execa', 'unicorn-magic', 'npm-run-path'],
  },
});
