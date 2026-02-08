//@ts-check

'use strict';

const path = require('path');
const DuplicatePackageCheckerPlugin = require('@cerner/duplicate-package-checker-webpack-plugin');

/**
 * Duplicate Package Checker Plugin Configuration
 *
 * WHY: With npm workspaces and file: protocol dependencies, diamond dependency patterns can occur:
 *   thorg-presentation → @thorg/wysiwyg-editor → @thorg/core-shared
 *   thorg-presentation → @thorg/core-shared
 *
 * If versions differ (due to version drift, incorrect resolution, or nested node_modules),
 * webpack would bundle MULTIPLE copies of the same package, causing:
 *   - Increased bundle size
 *   - Runtime bugs (instanceof checks fail across versions)
 *   - State isolation issues (singletons become multiple instances)
 *
 * This plugin FAILS the build if duplicate packages are detected, catching issues early.
 */
/**
 * Known acceptable duplicates from transitive third-party dependencies.
 * These are outside our control and have been verified to not cause runtime issues.
 * Add to this list only when:
 *   1. The duplicate is from transitive dependencies we don't control
 *   2. The duplicate has been verified to not cause runtime issues
 *   3. There's a comment explaining why it's acceptable
 */
const KNOWN_ACCEPTABLE_DUPLICATES = new Set([
  // winston and tar-stream use different versions of readable-stream
  // Both are stable stream implementations that don't share state
  'readable-stream',
  // Various packages use different safe-buffer versions
  // Buffer polyfill with no shared state concerns
  'safe-buffer',
  // decompress-* packages use different file-type versions
  // Stateless file signature detection, no shared state
  'file-type',
  // decompress-unzip and execa use different get-stream versions
  // Stateless stream-to-value conversion, no shared state
  'get-stream',
  // decompress-tar, winston, and execa use different is-stream versions
  // Stateless type checking utility, no shared state
  'is-stream',
  // readable-stream and to-buffer use different isarray versions
  // Stateless Array.isArray polyfill, no shared state
  'isarray',
  // cross-spawn and npm-run-path use different path-key versions
  // Stateless PATH env key getter, no shared state
  'path-key',
  // decompress and make-dir use different pify versions
  // Stateless promisify utility, no shared state
  'pify',
]);

const duplicatePackageCheckerConfig = {
  verbose: true,
  emitError: true, // Fail the build on duplicates
  strict: true, // Treat warnings as errors
  exclude: (instance) => KNOWN_ACCEPTABLE_DUPLICATES.has(instance.name),
};

//@ts-check
/** @typedef {import('webpack').Configuration} WebpackConfig **/

/**
 * Get the appropriate devtool (source map).
 *
 * I tried 'eval-cheap-module-source-map' but it did not appear to improve performance
 * Hence, just keeping it as simple singel value for now.
 *
 * Production: 'source-map' (default)
 *   - Full source maps with original source code included
 *   - Separate .map files generated
 *   - Best debugging experience for production issues
 *   - Allows users to see original TypeScript source
 *    (more interesting code will be in kotlin anyway)
 *
 * @returns {string} The devtool configuration
 */
function getDevtool() {
  return 'source-map';
}

/** @type WebpackConfig */
const extensionConfig = {
  target: 'node', // VS Code extensions run in a Node.js-context 📖 -> https://webpack.js.org/configuration/node/
  mode: 'none', // this leaves the source code as close as possible to the original (when packaging we set this to 'production')
  cache: {
    type: 'filesystem',
  },
  entry: './src/extension.ts', // the entry point of this extension, 📖 -> https://webpack.js.org/configuration/entry-context/
  output: {
    // the bundle is stored in the 'dist' folder (check package.json), 📖 -> https://webpack.js.org/configuration/output/
    path: path.resolve(__dirname, 'dist'),
    filename: 'extension.js',
    libraryTarget: 'commonjs2',
  },
  externals: {
    vscode: 'commonjs vscode', // the vscode-module is created on-the-fly and must be excluded. Add other modules that cannot be webpack'ed, 📖 -> https://webpack.js.org/configuration/externals/
    // modules added here also need to be added in the .vscodeignore file
  },
  resolve: {
    // support reading TypeScript and JavaScript files, 📖 -> https://github.com/TypeStrong/ts-loader
    extensions: ['.ts', '.js', '.tsx', '.jsx'],
    alias: {
      // Kotlin/JS module (NodeJS-specific) - not an npm workspace, needs alias
      '@thorg/kotlin-core-nodejs': path.resolve(__dirname, 'kotlin-libs/thorgCoreNodeJS'),
    },
  },
  module: {
    rules: [
      {
        test: /\.(ts|tsx)$/,
        exclude:
          /node_modules|\.test\.(ts|tsx)$|\.testutil\.(ts|tsx)$|\.integtest\.(ts|tsx)$|\.loadtest\.(ts|tsx)$|\.vscode-test\.(ts|tsx)$|test\//, // Exclude node_modules and all test files
        use: [
          {
            loader: 'ts-loader',
          },
        ],
      },
      // Add CSS module support for the extension
      {
        test: /\.module\.css$/,
        use: [
          'style-loader',
          {
            loader: 'css-loader',
            options: {
              modules: {
                localIdentName: '[name]__[local]___[hash:base64:5]',
              },
              importLoaders: 1,
            },
          },
        ],
      },
      // Global CSS
      {
        test: /\.css$/,
        exclude: /\.module\.css$/,
        use: ['style-loader', 'css-loader'],
      },
    ],
  },
  devtool: getDevtool(),
  infrastructureLogging: {
    level: 'log', // enables logging required for problem matchers
  },
  plugins: [new DuplicatePackageCheckerPlugin(duplicatePackageCheckerConfig)],
};

/** @type WebpackConfig */
const webviewConfig = {
  target: 'web',
  mode: 'development',
  cache: {
    type: 'filesystem',
  },
  entry: {
    thorg: './webview/thorg/index.tsx',
    // For future webviews:
    // anotherView: './webview/anotherView/index.tsx',
  },
  output: {
    path: path.resolve(__dirname, 'dist', 'webview'),
    filename: '[name]-bundle.js',
    globalObject: 'this',
  },
  resolve: {
    extensions: ['.ts', '.tsx', '.js', '.jsx'],
    alias: {
      // Kotlin/JS module (browser-safe) - not an npm workspace, needs alias
      '@thorg/kotlin-core-shared': path.resolve(__dirname, 'kotlin-libs/thorgCoreShared'),
    },
  },
  module: {
    rules: [
      {
        test: /\.(ts|tsx)$/,
        exclude:
          /node_modules|\.test\.(ts|tsx)$|\.testutil\.(ts|tsx)$|\.integtest\.(ts|tsx)$|\.loadtest\.(ts|tsx)$|\.vscode-test\.(ts|tsx)$|test\//,
        use: [
          {
            loader: 'ts-loader',
            options: {
              configFile: path.resolve(__dirname, 'webview/tsconfig.json'),
              // Use the webview-specific tsconfig with DOM lib and JSX support
            },
          },
        ],
      },
      // Add support for CSS modules
      {
        test: /\.module\.css$/,
        use: [
          'style-loader',
          {
            loader: 'css-loader',
            options: {
              modules: {
                localIdentName: '[name]__[local]___[hash:base64:5]',
                exportLocalsConvention: 'camelCase',
                // Enable CSS modules for all files
                auto: true,
              },
              importLoaders: 1,
              esModule: false, // Use CommonJS exports to match the compiled code
            },
          },
        ],
      },
      // Global CSS
      {
        test: /\.css$/,
        exclude: /\.module\.css$/,
        use: ['style-loader', 'css-loader'],
      },
    ],
  },
  devtool: getDevtool(),
  infrastructureLogging: { level: 'log' },
  plugins: [new DuplicatePackageCheckerPlugin(duplicatePackageCheckerConfig)],
};

module.exports = [extensionConfig, webviewConfig];
