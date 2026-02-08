# Review: Move ui-libs/thorg-wysiwyg-editor-ts to libs/ui/thorg-wysiwyg-editor-ts (Iteration 2)

## Status: CONVERGED

All 5 issues from the previous review have been resolved.

## Verification Summary

| Previous Issue | Status | Verification |
|---|---|---|
| CRITICAL #1: Broken path in `tsconfig.app.json` | FIXED | Line 29 now reads `../../../asgard-core-shared-ts` |
| CRITICAL #2: Broken path in `package.json` | FIXED | Line 15 now reads `file:../../../asgard-core-shared-ts` |
| CRITICAL #3: Broken paths in `package-lock.json` | FIXED | All 3 occurrences (lines 11, 47, 134) updated; lock file regenerated via `npm install` |
| IMPORTANT #4: Tests not validating wysiwyg editor | RESOLVED | 39 test files, 642 tests pass in wysiwyg editor |
| Suggestion #5: Stale dendron note references | FIXED | Both paths in `t.m.repos.thorg-wysiwyg-editor-ts.md` updated |

## Test Results

- `npm run test:run` (wysiwyg editor): 39 test files, 642 tests -- all pass
- `./compile.sh`: passes

## Stale `ui-libs` Reference Sweep

Searched the entire repository for remaining `ui-libs` references:
- **Within `thorg-vscode/` (excluding `.ai_out/`)**: Zero remaining -- clean.
- **Within entire repo (excluding `.ai_out/`)**: One file remaining (see follow-up below).

## Follow-Up Item (Outside Original Scope)

### Root-level `build.gradle.kts` has stale `ui-libs` references

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-4/build.gradle.kts`

This is a separate file from the thorg-vscode level `build.gradle.kts` (which was correctly updated). The root-level file contains 8 stale `ui-libs` references on lines 73, 123, and 150-156:

```kotlin
// Line 73 (sourceDirs)
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src"),

// Line 123 (testSourceDirs)
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/src/test"),

// Lines 150-156 (excludeDirs)
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/.ai_out"),
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/.tmp"),
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/dist"),
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/node_modules"),
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/out"),
file("source/app/thorg-vscode/ui-libs/thorg-wysiwyg-editor-ts/build"),
```

**Fix:** Replace `ui-libs/thorg-wysiwyg-editor-ts` with `libs/ui/thorg-wysiwyg-editor-ts` in all 8 occurrences. This file configures IDE indexing (source/test/exclude directories), so stale paths mean the IDE may not properly index the wysiwyg editor source after the move.

## What Was Done Correctly

- All three CRITICAL broken relative paths fixed (`tsconfig.app.json`, `package.json`, `package-lock.json`).
- `package-lock.json` properly regenerated via `npm install` (not manually edited).
- Dendron note documentation updated.
- All tests pass, including the wysiwyg editor tests that were previously broken.
- `compile.sh` passes.
- No stale `ui-libs` references remain in any thorg-vscode source, config, or documentation files.
