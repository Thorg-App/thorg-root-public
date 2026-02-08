# Implementation Plan: External/Internal Directory Separation

## Status: COMPLETED

All steps executed successfully. 39 test suites (642 tests) pass. TypeScript compilation passes with zero errors.

## Goal
Reorganize `src/` into `src/external/` (public API) and `src/internal/` (implementation details) with barrel files and package.json exports.

## Completed Steps

1. Checked stale constants file - NOT stale (different content). Moved root `ThorgMarkdownEditorConstants.ts` to `src/internal/constants/MilkdownListenerConstants.ts`.
2. git mv files to new locations (external/ and internal/).
3. Created barrel files (`src/external/index.ts`, `src/index.ts`).
4. Updated ALL imports across ~30+ files. Key pattern: types moved from `src/types/` to `src/external/wiki-link-types.ts`, requiring deep relative path updates in internal plugins.
5. Updated package.json with `exports` field.
6. Removed old directories (`src/components/`, `src/types/`).
7. Updated CLAUDE.md auto_load files and regenerated CLAUDE.md.
8. Ran tests (39/39 suites, 642/642 tests pass) and TypeScript compilation (0 errors).
9. Wrote public context file.
