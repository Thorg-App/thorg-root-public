# Review: Move core-shared libraries to libs/core-shared/

## Summary

Two libraries were moved from the thorg-vscode root to `libs/core-shared/`:
- `asgard-core-shared-ts/` -> `libs/core-shared/asgard-core-shared-ts/`
- `thorg-core-shared-ts/` -> `libs/core-shared/thorg-core-shared-ts/`

All path references across the codebase (27 files) were updated to reflect the new locations. Package names remain unchanged (`@asgard/core-shared`, `@thorg/core-shared`).

**Overall Assessment: PASS -- the change is correct and complete.**

## Verification Results

### Build
- `npm run compile` -- PASSES (both extension and webview webpack bundles compile successfully)

### Tests
- All unit tests PASS across all libraries:
  - `unittest:asgard-core-shared` -- 0 tests (passWithNoTests, as before)
  - `unittest:core-shared` -- 372 tests passed
  - `unittest:core` -- 637 tests passed
  - `unittest:presentation` -- 26 tests passed
  - `unittest:vscode-shared` -- 21 tests passed
- Integration test failures are exclusively server-dependent tests (`ThorgServerClient.integtest.ts`, `ThorgSSEClient.eventDelivery.integtest.ts`) that require a running Thorg server -- pre-existing failures unrelated to this change.

### Lint
- Zero errors, only pre-existing warnings (unused imports).

## No CRITICAL Issues

No security, correctness, or data loss issues found.

## No IMPORTANT Issues

No architecture violations or maintainability concerns.

## Suggestions

### 1. Stale `package-lock.json` in wysiwyg editor

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/package-lock.json`

The `package.json` was correctly updated to `"@asgard/core-shared": "file:../../core-shared/asgard-core-shared-ts"`, but the `package-lock.json` still contains the old path `file:../../../asgard-core-shared-ts`. This file is not in the root workspaces, so `npm install` at root doesn't regenerate it.

**Impact:** Low. Running `npm install` inside the wysiwyg editor directory will fix it, and the `package.json` (source of truth) is correct. However, anyone doing a fresh `npm install` in that directory will get the regenerated paths anyway.

**Suggestion:** Run `cd libs/ui/thorg-wysiwyg-editor-ts && npm install` to regenerate the lock file, or note it as a known stale artifact.

### 2. Extraneous entry in root `package-lock.json`

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/package-lock.json` (lines 98-102)

There is a leftover entry `"asgard-core-shared-ts": { "extraneous": true }` at the old root-level path. npm correctly marks it as extraneous (it's not a real dependency), so this is harmless and will likely be cleaned up on the next `npm install` or `npm prune`.

**Impact:** None. Cosmetic only.

## Path Correctness Verification

All relative paths verified by filesystem resolution:

| File | Path | Resolves To | Status |
|------|------|-------------|--------|
| `libs/core-shared/asgard-core-shared-ts/tsconfig.json` | `extends: ../../../tsconfig.base.json` | `thorg-vscode/tsconfig.base.json` | Correct |
| `libs/core-shared/thorg-core-shared-ts/tsconfig.json` | `extends: ../../../tsconfig.base.json` | `thorg-vscode/tsconfig.base.json` | Correct |
| `libs/core-shared/thorg-core-shared-ts/tsconfig.json` | `references: ../asgard-core-shared-ts` | `libs/core-shared/asgard-core-shared-ts` | Correct |
| `libs/core-shared/thorg-core-shared-ts/tsconfig.json` | `references: ../../../thorg-test-tools-ts` | `thorg-vscode/thorg-test-tools-ts` | Correct |
| `tsconfig.json` (root) | `references: ./libs/core-shared/asgard-core-shared-ts` | Correct | Correct |
| `tsconfig.json` (root) | `references: ./libs/core-shared/thorg-core-shared-ts` | Correct | Correct |
| `thorg-core-ts/tsconfig.json` | `references: ../libs/core-shared/thorg-core-shared-ts` | Correct | Correct |
| `thorg-presentation/tsconfig.json` | `references: ../libs/core-shared/thorg-core-shared-ts` | Correct | Correct |
| `thorg-vscode-shared-ts/tsconfig.json` | `references: ../libs/core-shared/thorg-core-shared-ts` | Correct | Correct |
| `webview/tsconfig.json` | `references: ../libs/core-shared/thorg-core-shared-ts` | Correct | Correct |
| `libs/ui/thorg-wysiwyg-editor-ts/package.json` | `file:../../core-shared/asgard-core-shared-ts` | Correct | Correct |
| `libs/ui/thorg-wysiwyg-editor-ts/tsconfig.app.json` | `references: ../../core-shared/asgard-core-shared-ts` | Correct | Correct |
| `.storybook/main.ts` | `../libs/core-shared/thorg-core-shared-ts/src` | Correct | Correct |
| `.eslintrc.js` | `libs/core-shared/thorg-core-shared-ts/**/*.ts` | Correct | Correct |
| All vitest configs | `libs/core-shared/...` paths | Correct | Correct |
| `package.json` | workspaces entries | `libs/core-shared/...` | Correct |
| `package.json` | npm scripts | `libs/core-shared/...` | Correct |

## Completeness Check

Searched for any remaining references to old root-level paths (`./asgard-core-shared-ts`, `./thorg-core-shared-ts`, `../asgard-core-shared-ts`, `../thorg-core-shared-ts`). Found references only in:
- **Comments/documentation strings** -- Acceptable (library names, not paths)
- **`dist/` output** -- Will be regenerated on next build
- **Stale `package-lock.json`** in wysiwyg editor -- Noted above as suggestion
- **Root `package-lock.json` extraneous entry** -- Noted above as suggestion

No missed path references in any source, config, or build files.

## Documentation Updates Needed

None. The CLAUDE.md files correctly describe the library structure at a high level (using library names, not paths), so they remain accurate.
