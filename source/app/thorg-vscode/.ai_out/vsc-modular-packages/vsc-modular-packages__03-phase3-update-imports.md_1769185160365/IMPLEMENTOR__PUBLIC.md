# Phase 3: Update Imports and Remove Aliases - Implementation Complete

## Status: DONE

## Summary

Successfully migrated all imports from old `thorg-*-ts` and `ThorgKotlinMP-*` package names to new `@thorg/*` package names.

## Changes Made

### Phase 3.1: Update Source File Imports

Updated all TypeScript source files to use new package names:

| Old Name | New Package Name | Files Updated |
|----------|------------------|---------------|
| `thorg-core-shared-ts` | `@thorg/core-shared` | ~300 imports |
| `thorg-core-ts` | `@thorg/core` | ~65 imports |
| `thorg-presentation` | `@thorg/presentation` | ~4 imports |
| `thorg-vscode-shared-ts` | `@thorg/vscode-shared` | ~8 imports |
| `ThorgKotlinMP-thorgCoreShared` | `@thorg/kotlin-core-shared` | ~3 imports |
| `ThorgKotlinMP-thorgCoreNodeJS` | `@thorg/kotlin-core-nodejs` | ~1 import |

Both single-quoted and double-quoted import statements were updated.

### Phase 3.2: Update TSConfig Paths

Updated all tsconfig.json files:

1. **`thorg-core-shared-ts/tsconfig.json`**:
   - Kept `thorg-test-tools-ts` paths (not a workspace package)
   - Updated `ThorgKotlinMP-thorgCoreShared` to `@thorg/kotlin-core-shared`

2. **`thorg-vscode-shared-ts/tsconfig.json`**:
   - Removed paths section (npm workspaces handle resolution)

3. **`thorg-core-ts/tsconfig.json`**:
   - Removed paths section

4. **`thorg-presentation/tsconfig.json`**:
   - Removed TS library paths
   - Kept `thorg-test-tools-ts` paths

5. **`webview/tsconfig.json`**:
   - Removed TS library paths
   - Updated KotlinJS path to `@thorg/kotlin-core-shared`

6. **Root `tsconfig.json`**:
   - Removed all TS library paths
   - Updated KotlinJS path to `@thorg/kotlin-core-nodejs`

### Phase 3.3: Update Webpack Aliases

Updated `webpack.config.js`:

1. **extensionConfig.resolve.alias**:
   - Removed all TS library aliases
   - Kept only `@thorg/kotlin-core-nodejs`

2. **webviewConfig.resolve.alias**:
   - Removed all TS library aliases and `-src` aliases
   - Kept only `@thorg/kotlin-core-shared`

### Phase 3.4: Update Storybook Configuration

Updated `.storybook/main.ts`:
- Changed `thorg-core-ts` to `@thorg/core`
- Changed `thorg-core-shared-ts` to `@thorg/core-shared`
- Changed `thorg-presentation` to `@thorg/presentation`
- Kept pointing to src directories for hot reload

### Phase 3.5: Update Vitest Configurations

Updated all 10 vitest config files with aliases:
- `src/vitest.unittest.config.mts`
- `src/vitest.integtest.config.mts`
- `thorg-core-ts/vitest.unittest.config.mts`
- `thorg-core-ts/vitest.integtest.config.mts`
- `thorg-core-ts/vitest.loadtest.config.mts`
- `thorg-core-shared-ts/vitest.unittest.config.mts`
- `thorg-presentation/vitest.unittest.config.mts`
- `thorg-presentation/vitest.integtest.config.mts`
- `thorg-vscode-shared-ts/vitest.unittest.config.mts`
- `vitest.intellij.test.config.mts`

## Verification Results

### Acceptance Criteria

- [x] All imports use `@thorg/*` naming
- [x] No imports use old `thorg-*-ts` or `ThorgKotlinMP-*` names
- [x] Webpack aliases only contain KotlinJS entries (pointing to new names)
- [x] TSConfig paths only contain KotlinJS and thorg-test-tools-ts entries
- [x] `./compile.sh` succeeds
- [x] Tests pass (852/853 passed - 1 unrelated server-dependent integration test failed)
- [x] `npm run build-storybook` succeeds

### Test Results

```
Test Files: 1 failed | 32 passed (33)
Tests: 1 failed | 852 passed (853)
```

The single failure is `ThorgSSEClient.eventDelivery.integtest.ts` which requires a running server (404 error). This is not related to the import migration.

## Technical Notes

1. **TypeScript Incremental Build Issue**: After cleaning dist directories, `tsc --build` required `--force` flag to generate output. This is a TypeScript incremental build quirk when project references have stale build info.

2. **Both Quote Styles**: The codebase uses both single and double quotes for imports. Both patterns were updated.

3. **KotlinJS Packages**: These still need explicit paths/aliases because:
   - They don't have `types` field in package.json
   - TypeScript needs explicit path resolution for type declarations
   - The physical files still have old names (`ThorgKotlinMP-*.js`)

## Files Modified

### Configuration Files
- `webpack.config.js`
- `tsconfig.json` (root)
- `thorg-core-ts/tsconfig.json`
- `thorg-core-shared-ts/tsconfig.json`
- `thorg-presentation/tsconfig.json`
- `thorg-vscode-shared-ts/tsconfig.json`
- `webview/tsconfig.json`
- `.storybook/main.ts`
- `src/vitest.unittest.config.mts`
- `src/vitest.integtest.config.mts`
- `thorg-core-ts/vitest.unittest.config.mts`
- `thorg-core-ts/vitest.integtest.config.mts`
- `thorg-core-ts/vitest.loadtest.config.mts`
- `thorg-core-shared-ts/vitest.unittest.config.mts`
- `thorg-presentation/vitest.unittest.config.mts`
- `thorg-presentation/vitest.integtest.config.mts`
- `thorg-vscode-shared-ts/vitest.unittest.config.mts`
- `vitest.intellij.test.config.mts`

### Source Files
- ~380 TypeScript files across all directories with import statements updated
