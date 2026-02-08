import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    include: ['thorg-vscode-shared-ts/src/**/*.integtest.ts'],
    environment: 'node',
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['thorg-vscode-shared-ts/src/**/*.ts'],
      exclude: [
        'thorg-vscode-shared-ts/src/**/*.test.ts',
        'thorg-vscode-shared-ts/src/**/*.integtest.ts',
        'thorg-vscode-shared-ts/src/**/*.d.ts',
      ],
    },
  },
  root: process.cwd(),
});
