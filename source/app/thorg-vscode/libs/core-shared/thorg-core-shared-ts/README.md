# Thorg Core Shared TypeScript Library

`thorg-core-shared-ts`

This library is intended to hold shared, platform-agnostic TypeScript code that can be used by both `thorg-core-ts` (Node.js environment) and `thorg-presentation` (browser/webview environment) without causing dependency issues or requiring polyfills for Node.js specific modules in the presentation layer.

This library must **NOT have Node.js-specific dependencies**.

## Development

### Testing

Tests are collocated with the source files and use Vitest as the testing framework. Test files should be named with the `.test.ts` suffix for unit tests and `.integtest.ts` for integration tests.

To run tests (from the root `thorg-vscode` directory):

```bash
npm run test:core-shared            # Run all tests for thorg-core-shared-ts
npm run unittest:core-shared        # Run unit tests for thorg-core-shared-ts
npm run unittest:core-shared:watch  # Run unit tests in watch mode
npm run unittest:core-shared:coverage # Run unit tests with coverage report
npm run integtest:core-shared       # Run integration tests for thorg-core-shared-ts
``` 
