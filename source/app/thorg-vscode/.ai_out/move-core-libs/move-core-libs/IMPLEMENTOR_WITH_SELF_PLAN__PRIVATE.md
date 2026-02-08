# Move Core-Shared Libraries - Private Implementation Notes

## Status: COMPLETED

## Plan Executed

**Goal**: Move `asgard-core-shared-ts/` and `thorg-core-shared-ts/` to `libs/core-shared/`

### Steps Completed
1. [x] `git mv` both directories to `libs/core-shared/`
2. [x] Updated root `package.json` - workspaces array + all script paths
3. [x] Updated all `tsconfig.json` files (7 files)
4. [x] Updated all vitest config files (13 files)
5. [x] Updated other configs: `.eslintrc.js`, `.storybook/main.ts`, wysiwyg `package.json` and `tsconfig.app.json`
6. [x] `npm install` - succeeded
7. [x] `npm run compile` - succeeded (both extension and webview bundles)
8. [x] All unit tests pass across all libraries

## Files Modified

### Moved Directories
- `asgard-core-shared-ts/` -> `libs/core-shared/asgard-core-shared-ts/`
- `thorg-core-shared-ts/` -> `libs/core-shared/thorg-core-shared-ts/`

### Root Config Updates
- `package.json` - workspaces, compile scripts, vitest script paths
- `tsconfig.json` - exclude list, references
- `.eslintrc.js` - file patterns for thorg-core-shared-ts rules
- `.storybook/main.ts` - resolve aliases and module rule paths
- `vitest.intellij.test.config.mts` - include patterns and resolve alias

### Inside Moved Libraries
- `libs/core-shared/asgard-core-shared-ts/tsconfig.json` - extends path
- `libs/core-shared/thorg-core-shared-ts/tsconfig.json` - extends path, paths, references
- `libs/core-shared/asgard-core-shared-ts/vitest.unittest.config.mts` - include/coverage paths
- `libs/core-shared/asgard-core-shared-ts/vitest.integtest.config.mts` - include path
- `libs/core-shared/thorg-core-shared-ts/vitest.unittest.config.mts` - include/coverage paths
- `libs/core-shared/thorg-core-shared-ts/vitest.integtest.config.mts` - include/coverage paths

### Dependent Library Updates
- `thorg-core-ts/tsconfig.json` - reference path
- `thorg-core-ts/vitest.unittest.config.mts` - resolve alias
- `thorg-core-ts/vitest.integtest.config.mts` - resolve alias
- `thorg-core-ts/vitest.loadtest.config.mts` - resolve alias
- `thorg-presentation/tsconfig.json` - reference path
- `thorg-presentation/vitest.unittest.config.mts` - resolve alias
- `thorg-presentation/vitest.integtest.config.mts` - resolve alias
- `thorg-vscode-shared-ts/tsconfig.json` - reference path
- `thorg-vscode-shared-ts/vitest.unittest.config.mts` - resolve alias
- `webview/tsconfig.json` - reference path
- `src/vitest.unittest.config.mts` - resolve alias
- `src/vitest.integtest.config.mts` - resolve alias
- `libs/ui/thorg-wysiwyg-editor-ts/package.json` - file: dependency path
- `libs/ui/thorg-wysiwyg-editor-ts/tsconfig.app.json` - reference path

## Key Decisions
- npm package names (`@asgard/core-shared`, `@thorg/core-shared`) are UNCHANGED
- `workspace:*` protocol dependencies resolve automatically via workspace config
- `thorg-core-shared-ts` reference to sibling `asgard-core-shared-ts` stays as `../asgard-core-shared-ts` since both are in `libs/core-shared/`
- Integration test failures in `thorg-core-ts` are pre-existing (require running server), not caused by this change
