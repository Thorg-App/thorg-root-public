# External/Internal Directory Separation - Summary

## What Was Done

Reorganized the `src/` directory of `thorg-wysiwyg-editor-ts` to separate the public API surface (`src/external/`) from internal implementation details (`src/internal/`), with barrel files and package.json exports to enforce import boundaries.

### Changes Made

1. **Created `src/external/`** (public API surface):
   - `ThorgMarkdownEditor.tsx` (moved from `src/components/`)
   - `ThorgMarkdownEditor.test.tsx` (moved from `src/components/`)
   - `wiki-link-types.ts` (moved from `src/types/wiki-link.ts`)
   - `index.ts` (new barrel exporting all public symbols)

2. **Created `src/internal/`** (implementation details):
   - `plugins/` (moved from `src/plugins/`)
   - `context/` (moved from `src/context/`)
   - `constants/` (moved from `src/constants/`, plus consolidated root constants file)
   - `styling/` (moved from `src/styling/`)

3. **Created top-level barrel** `src/index.ts` re-exporting from `src/external/`.

4. **Updated package.json** with `exports` field pointing to `src/index.ts`.

5. **Updated all imports** across 30+ files to reflect new paths.

6. **Removed old directories** (`src/components/`, `src/types/`).

7. **Updated CLAUDE.md** auto_load files (`0_component_interface.md`, `0_project_overview.md`, `2_ts_coding_standards.md`) and regenerated CLAUDE.md.

### Stale File Analysis

`src/ThorgMarkdownEditorConstants.ts` was NOT stale -- it contained `MILKDOWN_LISTENER_DEBOUNCE_MS` (test infrastructure), completely different from `src/constants/ThorgMarkdownEditorConstants.ts` (wiki-link constants). Moved to `src/internal/constants/MilkdownListenerConstants.ts` with a descriptive name.

## Decisions

- **Types in external/**: `wiki-link-types.ts` is the consumer-facing type contract, so it belongs in `src/external/`. Internal plugins import from `../../../external/wiki-link-types` since they consume these types but don't own them.
- **Root constants renamed**: The root `ThorgMarkdownEditorConstants.ts` was renamed to `MilkdownListenerConstants.ts` to better describe its content (debounce timing for Milkdown listeners).
- **No logic changes**: This was a pure structural refactoring. All files were moved using `git mv` to preserve history. No behavioral changes were made.

## Verification

- TypeScript compilation: 0 errors
- Tests: 39/39 suites passed, 642/642 tests passed
- All moves done via `git mv` for history preservation
