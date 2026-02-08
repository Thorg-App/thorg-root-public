# Thorg Presentation Library

React components and presentation logic for Thorg applications.

## Development

### Testing

Tests are collocated with the source files (`src/`) and use Vitest with the `jsdom` environment for component testing. Test files should be named with the `.test.tsx` or `.test.ts` suffix.

To run tests (from the root directory):

```bash
npm run test:presentation          # Run all presentation tests
npm run test:presentation:watch    # Run presentation tests in watch mode
npm run test:presentation:coverage # Run presentation tests with coverage report
npm run test                       # Run all tests (core and presentation)
```

Example test file structure:

```
src/
  |- MyComponent.tsx       # Source component file
  |- MyComponent.test.tsx  # Test file for MyComponent.tsx
```

## Architecture

This library contains presentation components and logic for Thorg applications. It:

- Uses React for building UI components
- Is independent of VSCode APIs (no direct `vscode` imports)
- May import from `thorg-core-ts` for business logic and types
- Is used by the main VSCode extension code in `thorg-vscode/src`

Per the Thorg architecture principles, the presentation layer should:
1. Contain UI/view-specific code (React components)
2. Remain agnostic to the VSCode API surface
3. Focus on reusable presentation logic that could potentially be used in other contexts 

## Storybook Integration
[Storybook Integration](../doc/internal/storybook_integration.md): provides a detailed guide on how to set up and use Storybook for developing and showcasing UI components in isolation. It includes instructions for running Storybook, writing stories, and building Storybook for deployment.
