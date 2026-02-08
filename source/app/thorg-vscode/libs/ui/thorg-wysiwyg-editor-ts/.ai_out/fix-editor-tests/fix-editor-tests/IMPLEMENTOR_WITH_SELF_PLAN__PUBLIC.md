# Fix: Multiple React Instances in DevBootstrapApp Tests

## Summary

Fixed 5 failing tests in `src/internal/dev/DevBootstrapApp.test.tsx` caused by multiple React instances being loaded during test execution.

## Root Cause

The `thorg_thorg-react-primitives` package is linked via `file:../thorg-react-primitives` in package.json. This package:
1. Exports raw TypeScript files (not compiled)
2. Has `react` and `react-dom` as regular dependencies (not peerDependencies)

When Vitest processes the linked TypeScript files, React imports within `thorg-react-primitives` resolved to that package's own `node_modules/react`, creating a second React instance. This caused the error:

```
Error: A React Element from an older version of React was rendered.
```

The error manifested specifically in the `<WikiLinkHasMultipleTargetNotesIcon>` component imported from `thorg_thorg-react-primitives`.

## Solution

Added a `resolve.alias` configuration in `vite.config.ts` to force all React imports to resolve to the same instance:

```typescript
import path from 'node:path'

resolve: {
  alias: {
    'react': path.resolve(__dirname, 'node_modules/react'),
    'react-dom': path.resolve(__dirname, 'node_modules/react-dom'),
  },
},
```

This ensures that regardless of where React is imported from (main package or linked packages), it always resolves to the single instance in `thorg-wysiwyg-editor-ts/node_modules/`.

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/vite.config.ts` - Added resolve.alias for react and react-dom

## Test Results

- **Before**: 5 tests failing with "Multiple copies of react" error
- **After**: All 12 tests in `DevBootstrapApp.test.tsx` pass
- **Full suite**: All 700 unit tests pass with no regressions

## Notes

- The `flushSync` warnings that appear during test runs are pre-existing Milkdown internal behavior (React 19 compatibility warnings) and unrelated to this fix
- A long-term solution would be to change `thorg-react-primitives` to use `react` as a peerDependency instead of a regular dependency, but the alias approach is a robust workaround that doesn't require changes to the linked package
