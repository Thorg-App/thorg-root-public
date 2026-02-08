// ESLint configuration for Thorg VSCode Extension
// Converted from JSON to JavaScript format for better maintainability and comments support

/** Rules for [thorg-core-shared-ts](thorg://notes/rr7j9194x4hacthmny8utld) */
class ThorgCoreSharedTS {
  static nodeJsBuiltInModules = [
    'assert',
    'async_hooks',
    'buffer',
    'child_process',
    'cluster',
    'console',
    'constants',
    'crypto',
    'dgram',
    'diagnostics_channel',
    'dns',
    'domain',
    'events',
    'fs',
    'http',
    'http2',
    'https',
    'inspector',
    'module',
    'net',
    'os',
    'path',
    'perf_hooks',
    'process',
    'punycode',
    'querystring',
    'readline',
    'repl',
    'stream',
    'string_decoder',
    'sys',
    'timers',
    'tls',
    'trace_events',
    'tty',
    'url',
    'util',
    'v8',
    'vm',
    'wasi',
    'worker_threads',
    'zlib',
  ];

  static thorgCoreSharedTsLink = '[thorg-core-shared-ts](thorg://notes/rr7j9194x4hacthmny8utld)';
  static thorgCoreTsLink = '[thorg-core-ts](thorg://notes/d9etxd0vu3b751semvn8spw)';
  static nodeJsRestrictionReason = `This library must remain environment-agnostic and should not rely on Node.js-specific APIs, so that we can take dependency on this from webviews without issues. ${ThorgCoreSharedTS.thorgCoreTsLink} can be a good place to add NodeJS reliant logic.`;

  static nodeDirectPathMessageTemplate = `Importing NodeJS built-in module is not allowed in the core library (${ThorgCoreSharedTS.thorgCoreSharedTsLink}). ${ThorgCoreSharedTS.nodeJsRestrictionReason}`;

  // Message for 'node:' prefixed imports (e.g., import 'node:fs')
  static nodePrefixPatternMessage = `Importing NodeJS built-in module using the 'node:' prefix is not allowed in the core library (${ThorgCoreSharedTS.thorgCoreSharedTsLink}). ${ThorgCoreSharedTS.nodeJsRestrictionReason}`;

  // Generate path objects for each Node.js built-in module for the 'paths' configuration
  static getRestrictedNodePathObjects() {
    return ThorgCoreSharedTS.nodeJsBuiltInModules.map((moduleName) => ({
      name: moduleName,
      message: ThorgCoreSharedTS.nodeDirectPathMessageTemplate,
    }));
  }

  // Node.js-only @thorg packages that cannot be imported in browser-safe packages
  static nodeOnlyThorgPackages = ['@thorg/core', '@thorg/kotlin-core-nodejs'];

  // Generate path objects for Node.js-only @thorg packages
  static getRestrictedNodeOnlyPackageObjects(contextMessage) {
    return ThorgCoreSharedTS.nodeOnlyThorgPackages.map((packageName) => ({
      name: packageName,
      message: `Importing "${packageName}" is not allowed here. ${contextMessage}`,
    }));
  }
}

module.exports = {
  root: true,
  parser: '@typescript-eslint/parser',
  parserOptions: {
    ecmaVersion: 6,
    sourceType: 'module',
  },
  plugins: ['@typescript-eslint', 'node', 'unused-imports'],
  rules: {
    '@typescript-eslint/naming-convention': [
      'warn',
      {
        selector: 'import',
        format: ['camelCase', 'PascalCase'],
      },
    ],
    // Prettier should be handling formatting rules hence we comment these formatting
    // related rules out.
    //
    // '@typescript-eslint/semi': 'warn',
    // 'semi': 'off',

    curly: 'warn',
    eqeqeq: 'warn',
    'no-throw-literal': 'warn',
    // Disallow synchronous methods from 'fs' and other modules. These can block
    // the event loop and degrade performance, not just of our extension but other
    // extensions and VSCode itself. Hence, it's very important to not have any
    // sync methods.
    'node/no-sync': 'error',
    // Automatically remove unused imports
    'unused-imports/no-unused-imports': 'warn',
  },
  // TODO: bring back libs/ui check for lint rules.
  ignorePatterns: ['.out', 'out', 'dist', '**/*.d.ts', 'libs/ui/**'],
  overrides: [
    // Core shared TypeScript library restrictions
    {
      files: ['libs/core-shared/thorg-core-shared-ts/**/*.ts'],
      rules: {
        'no-restricted-imports': [
          'error',
          {
            paths: [
              {
                name: 'vscode',
                message:
                  'Importing "vscode" is not allowed in the core library (thorg-core-shared-ts). Place VS Code specific logic in the main "src" directory (thorg-vscode/src). While keeping thorg-core-shared-ts free from VSCode dependencies.',
              },
              {
                name: 'react',
                message:
                  'Importing "react" is not allowed in the core library (thorg-core-shared-ts). UI-related code should be placed in the presentation layer (thorg-presentation).',
              },
              ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
              ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(
                'thorg-core-shared-ts must remain browser-safe.'
              ),
            ],
            patterns: [
              {
                group: ['node:*'],
                message: ThorgCoreSharedTS.nodePrefixPatternMessage,
              },
            ],
          },
        ],
      },
    },
    // Core TypeScript library restrictions
    {
      files: ['thorg-core-ts/**/*.ts'],
      rules: {
        'no-restricted-imports': [
          'error',
          {
            paths: [
              {
                name: 'vscode',
                message:
                  'Importing "vscode" is not allowed in the core library (thorg-core-ts). Place VS Code specific logic in the main "src" directory (thorg-vscode/src). While keeping thorg-core-ts free from VSCode dependencies.',
              },
              {
                name: 'react',
                message:
                  'Importing "react" is not allowed in the core library (thorg-core-ts). UI-related code should be placed in the presentation layer (thorg-presentation).',
              },
            ],
          },
        ],
      },
    },
    // Presentation layer restrictions (browser-safe)
    {
      files: ['thorg-presentation/**/*.ts', 'thorg-presentation/**/*.tsx'],
      rules: {
        'no-restricted-imports': [
          'error',
          {
            paths: [
              {
                name: 'vscode',
                message:
                  'Importing "vscode" is not allowed in the presentation library (thorg-presentation). VSCode API interaction should go up to thorg-vscode/src',
              },
              ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
              ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(
                'thorg-presentation must remain browser-safe.'
              ),
            ],
            patterns: [
              {
                group: ['node:*'],
                message:
                  'Node.js built-ins not allowed in thorg-presentation (browser-safe requirement).',
              },
            ],
          },
        ],
      },
    },
    // VSCode-shared library restrictions (browser-safe messaging layer)
    {
      files: ['thorg-vscode-shared-ts/**/*.ts'],
      rules: {
        'no-restricted-imports': [
          'error',
          {
            paths: [
              {
                name: 'vscode',
                message:
                  'Importing "vscode" is not allowed in thorg-vscode-shared-ts. This is shared between extension and webview - VSCode API is only available in the extension.',
              },
              {
                name: 'react',
                message:
                  'Importing "react" is not allowed in thorg-vscode-shared-ts. This is a messaging layer, not a UI layer.',
              },
              ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
              ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(
                'thorg-vscode-shared-ts must remain browser-safe for webview compatibility.'
              ),
            ],
            patterns: [
              {
                group: ['node:*'],
                message:
                  'Node.js built-ins not allowed in thorg-vscode-shared-ts (browser-safe requirement).',
              },
            ],
          },
        ],
      },
    },
    // Webview restrictions (browser context - runs in iframe)
    {
      files: ['webview/**/*.ts', 'webview/**/*.tsx'],
      rules: {
        'no-restricted-imports': [
          'error',
          {
            paths: [
              {
                name: 'vscode',
                message:
                  'Importing "vscode" is not allowed in webview. Webviews run in an iframe and cannot access the VSCode API directly. Use messaging via @thorg/vscode-shared instead.',
              },
              ...ThorgCoreSharedTS.getRestrictedNodePathObjects(),
              ...ThorgCoreSharedTS.getRestrictedNodeOnlyPackageObjects(
                'webview runs in browser context and must remain browser-safe.'
              ),
            ],
            patterns: [
              {
                group: ['node:*'],
                message: 'Node.js built-ins not allowed in webview (browser context).',
              },
            ],
          },
        ],
      },
    },
    // Restrict loadtest files to thorg-core-ts directory only
    {
      files: ['**/*.loadtest.ts', '**/*.loadtest.mts'],
      excludedFiles: ['thorg-core-ts/**/*.loadtest.ts', 'thorg-core-ts/**/*.loadtest.mts'],
      rules: {
        'no-restricted-syntax': [
          'error',
          {
            selector: 'Program',
            message:
              'Load test files (*.loadtest.ts, *.loadtest.mts) are only allowed in thorg-core-ts directory for now as that is the only place that is wired up to run load tests. (other folders will end up ignoring loadtest.ts files)',
          },
        ],
      },
    },
    // Restrict TypeScript files to only use allowed type suffixes
    {
      files: ['**/*.*.ts'],
      excludedFiles: [
        '**/*.loadtest.ts',
        '**/*.integtest.ts',
        '**/*.test.ts',
        '**/*.example.ts',
        '**/*.testutil.ts',
        '**/*.types.ts',
        '**/*.vscode-test.ts',
      ],
      rules: {
        'no-restricted-syntax': [
          'error',
          {
            selector: 'Program',
            message:
              'TypeScript files with dot-separated naming (name.type.ts) must use only allowed types: .loadtest.ts, .integtest.ts, .test.ts, .testutil.ts, example.ts, .types.ts, .vscode-test.ts or .ts (without extra dots). This prevents misspelled test file extensions that would be ignored by testing frameworks.',
          },
        ],
      },
    },
  ],
  extends: ['plugin:storybook/recommended', 'prettier'],
};
