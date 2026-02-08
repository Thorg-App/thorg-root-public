import { defineConfig } from 'vitest/config';
import * as path from 'path';
import { StructuredTestReporter } from './test-utils/StructuredTestReporter.mjs';

/**
 * @AnchorPoint("anchor_point.0rJ8n475zpGbIyJcwC18WWTg")
 * */
export default defineConfig({
  test: {
    reporters: ['default', new StructuredTestReporter()],
    include: [
      'libs/core-shared/thorg-core-shared-ts/src/**/*test.ts',
      'libs/core-shared/thorg-core-shared-ts/src/**/*integtest.ts',
      'thorg-core-ts/src/**/*test.ts',
      'thorg-core-ts/src/**/*test.tsx',
      'thorg-core-ts/src/**/*.integtest.ts',
      'thorg-core-ts/src/**/*.loadtest.ts',
      'thorg-presentation/src/**/*test.ts',
      'thorg-presentation/src/**/*integtest.ts',
      'libs/core-shared/thorg-core-shared-ts/src/**/*test.tsx',
      'thorg-presentation/src/**/*test.tsx',
      'thorg-presentation/src/**/*integtest.tsx',
      'src/**/*.test.ts',
      'src/**/*.integtest.ts',
    ],
    exclude: ['src/**/*.vscode-test.ts'],
    environment: 'node',
    // [Vitest File Parallelism](thorg://notes/6zzarmat5p9jdyncbzo9mc8l4)
    // @AnchorPoint("anchor_point.j9oxM8qpRHHp67CtOyq1Wquu.E")
    fileParallelism: false, // Enabled on Mac/Linux, disabled on Windows
    setupFiles: ['./src/test-setup/vscode-vitest-setup.ts'],
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html'],
      include: [
        'libs/core-shared/thorg-core-shared-ts/src/**/*.ts',
        'thorg-core-ts/src/**/*.ts',
        'thorg-presentation/src/**/*.ts',
        'src/**/*.ts',
      ],
      exclude: ['**/*.test.ts', '**/*.integtest.ts', '**/*.loadtest.ts', '**/*.vscode-test.ts', '**/*.d.ts'],
    },
  },
  root: process.cwd(),
  resolve: {
    alias: {
      '@thorg/core-shared': path.resolve(process.cwd(), 'libs/core-shared/thorg-core-shared-ts/src'),
      '@thorg/core': path.resolve(process.cwd(), 'thorg-core-ts/src'),
      '@thorg/presentation': path.resolve(process.cwd(), 'thorg-presentation/src'),
      '@thorg/vscode-shared': path.resolve(process.cwd(), 'thorg-vscode-shared-ts/src'),
      // Kotlin/JS modules for cross-platform test vectors
      '@thorg/kotlin-core-nodejs': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS.js'),
      '@thorg/kotlin-core-shared': path.resolve(process.cwd(), 'kotlin-libs/thorgCoreShared/kotlin/ThorgKotlinMP-thorgCoreShared.js'),
    },
  },
  ssr: {
    noExternal: ['execa', 'unicorn-magic', 'npm-run-path'],
  },
});
