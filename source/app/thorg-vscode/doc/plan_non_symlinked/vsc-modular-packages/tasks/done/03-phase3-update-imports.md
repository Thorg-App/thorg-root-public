# Task 03: Phase 3 - Update Imports and Remove Aliases

**Status:** DONE
**Phase:** Phase 3
**Completed:** 2026-01-23
**Depends On:** Task 02 (Enable Workspaces)
**High-Level Reference:** [vsc-modular-packages-high-level.md](../../vsc-modular-packages-high-level.md#phase-3-update-imports-and-remove-aliases-gradual)

## Goal

Update all imports to use new `@thorg/*` package names and remove redundant webpack aliases and tsconfig paths.

## Import Changes Summary

### TypeScript Libraries

| Current | New |
|---------|-----|
| `import { X } from 'thorg-core-shared-ts'` | `import { X } from '@thorg/core-shared'` |
| `import { X } from 'thorg-core-ts'` | `import { X } from '@thorg/core'` |
| `import { X } from 'thorg-presentation'` | `import { X } from '@thorg/presentation'` |
| `import { X } from 'thorg-vscode-shared-ts'` | `import { X } from '@thorg/vscode-shared'` |

### KotlinJS Libraries

| Current | New |
|---------|-----|
| `import { com } from 'ThorgKotlinMP-thorgCoreShared'` | `import { com } from '@thorg/kotlin-core-shared'` |
| `import { com } from 'ThorgKotlinMP-thorgCoreNodeJS'` | `import { com } from '@thorg/kotlin-core-nodejs'` |

## Requirements

### 1. Update Imports (All Source Files)

Search and replace imports in:
- `src/**/*.ts` (extension host)
- `webview/**/*.{ts,tsx}` (webview)
- `thorg-core-ts/**/*.ts`
- `thorg-core-shared-ts/**/*.ts`
- `thorg-presentation/**/*.{ts,tsx}`
- `thorg-vscode-shared-ts/**/*.ts`

### 2. Update Webpack Aliases

**webpack.config.js - extensionConfig:**

Before:
```javascript
resolve: {
  alias: {
    'thorg-core-ts': path.resolve(__dirname, 'thorg-core-ts/dist'),
    'thorg-core-shared-ts': path.resolve(__dirname, 'thorg-core-shared-ts/dist'),
    'thorg-vscode-shared-ts': path.resolve(__dirname, 'thorg-vscode-shared-ts/dist'),
    'thorg-presentation': path.resolve(__dirname, 'thorg-presentation/dist'),
    'thorg-test-tools-ts': path.resolve(__dirname, 'thorg-test-tools-ts/dist'),
    'ThorgKotlinMP-thorgCoreNodeJS': path.resolve(__dirname, 'kotlin-libs/thorgCoreNodeJS'),
  },
}
```

After:
```javascript
resolve: {
  alias: {
    // TS library aliases REMOVED - workspaces handle resolution
    // KotlinJS still needs explicit alias (non-standard package structure)
    '@thorg/kotlin-core-nodejs': path.resolve(__dirname, 'kotlin-libs/thorgCoreNodeJS'),
  },
}
```

**webpack.config.js - webviewConfig:**
```javascript
resolve: {
  alias: {
    // TS library aliases REMOVED
    '@thorg/kotlin-core-shared': path.resolve(__dirname, 'kotlin-libs/thorgCoreShared'),
  },
}
```

### 3. Update TSConfig Paths

**tsconfig.json (root):**

Before:
```json
{
  "compilerOptions": {
    "paths": {
      "thorg-core-ts": ["thorg-core-ts/dist/index"],
      "thorg-core-shared-ts": ["thorg-core-shared-ts/dist/index"],
      "thorg-presentation": ["thorg-presentation/dist/index"],
      "thorg-vscode-shared-ts": ["thorg-vscode-shared-ts/dist/index"],
      "thorg-test-tools-ts": ["thorg-test-tools-ts/dist/index"],
      "ThorgKotlinMP-thorgCoreNodeJS": ["kotlin-libs/thorgCoreNodeJS/kotlin/ThorgKotlinMP-thorgCoreNodeJS"]
    }
  }
}
```

After:
```json
{
  "compilerOptions": {
    "paths": {
      // KotlinJS still needs explicit path
      "@thorg/kotlin-core-nodejs": ["kotlin-libs/thorgCoreNodeJS/kotlin/@thorg-kotlin-core-nodejs"]
    }
  }
}
```

### 4. Simplify Library TSConfigs

Remove `paths` sections from library tsconfigs:
- `thorg-core-ts/tsconfig.json`
- `thorg-core-shared-ts/tsconfig.json`
- `thorg-presentation/tsconfig.json`
- `thorg-vscode-shared-ts/tsconfig.json`

Example (thorg-core-ts/tsconfig.json after):
```json
{
  "extends": "../tsconfig.base.json",
  "compilerOptions": {
    "composite": true,
    "outDir": "./dist",
    "rootDir": "./src"
    // paths section REMOVED
  },
  "references": [{ "path": "../thorg-core-shared-ts" }]
}
```

**Note**: TypeScript project `references` remain unchanged - they're for build ordering, not import resolution.

## Migration Strategy

Process one library at a time:
1. Update imports in a library (e.g., `'thorg-core-shared-ts'` → `'@thorg/core-shared'`)
2. Verify tests pass
3. Remove the old alias/path for that library
4. Repeat for each library

## Acceptance Criteria

- [x] All imports use `@thorg/*` naming
- [x] No imports use old `thorg-*-ts` or `ThorgKotlinMP-*` names
- [x] Webpack aliases only contain KotlinJS entries
- [x] TSConfig paths only contain KotlinJS entries (+ thorg-test-tools-ts)
- [x] Library tsconfigs have no paths sections (except KotlinJS + test-tools)
- [x] `./compile.sh` succeeds
- [x] `npm run test` passes (852/853, 1 unrelated server test)
- [x] Sanity check passes for each workspace package

## Files to Modify

### Import Updates
- All `.ts` and `.tsx` files in the project

### Configuration Files
- `webpack.config.js`
- `tsconfig.json` (root)
- `webview/tsconfig.json`
- `thorg-core-ts/tsconfig.json`
- `thorg-core-shared-ts/tsconfig.json`
- `thorg-presentation/tsconfig.json`
- `thorg-vscode-shared-ts/tsconfig.json`

## Notes

- This is the largest task - consider doing imports + aliases incrementally
- Test frequently during migration
- Both old and new names work during transition (workspaces enabled)
