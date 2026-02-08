# Code Review Fix Implementation - Wiki Link Feature

## Summary

Addressed 4 code review findings for the wiki-link feature:

### Issue 1: NestedMilkdownEditor Config Propagation Bug (IMPORTANT)

**Problem**: Nested editor used hardcoded default plugins instead of inheriting config from parent context, causing inconsistent rendering with custom alias positions.

**Fix**:
- Now gets `config` from `useWikiLinkContext()` in `NestedEditorCore`
- Creates plugins using `useMemo` with the inherited config
- Passes `config` prop to nested `WikiLinkContextProvider`

**Files Modified**:
- `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx`

### Issue 2: Plugin Loading Order Dependency (IMPORTANT)

**Problem**: Transclusion must load before wiki-link due to regex matching (`![[...]]` before `[[...]]`). This ordering was fragile and spread across multiple files.

**Fix**:
- Created `createWikiFeaturePlugins(config)` factory function
- Encapsulates the ordering requirement in a single location
- Returns combined plugins array with correct order guaranteed
- Also returns individual plugin results for view registration

**Files Created**:
- `src/plugins/wikiFeaturePlugins.ts`
- `src/plugins/wikiFeaturePlugins.test.ts` (7 tests)

**Files Modified**:
- `src/components/ThorgMarkdownEditor.tsx` - Uses new factory
- `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` - Uses new factory

### Issue 3: Extract TransclusionErrorBoundary (OPTIONAL)

**Fix**:
- Extracted error boundary to its own file for reusability
- Added export to barrel file

**Files Created**:
- `src/plugins/standard-transclusion/TransclusionErrorBoundary.tsx`

**Files Modified**:
- `src/plugins/standard-transclusion/StandardTransclusionView.tsx` - Now imports from extracted file
- `src/plugins/standard-transclusion/index.ts` - Added export

### Issue 4: Centralize isTextNode Type Guard (OPTIONAL)

**Problem**: `isTextNode()` type guard was duplicated in two remark plugins.

**Fix**:
- Created `src/plugins/shared/mdastUtils.ts` with centralized type guard
- Updated both files to import from shared location

**Files Created**:
- `src/plugins/shared/mdastUtils.ts`
- `src/plugins/shared/index.ts`
- `src/plugins/shared/mdastUtils.test.ts` (12 tests)

**Files Modified**:
- `src/plugins/wiki-link/remarkWikiLink.ts` - Imports from shared
- `src/plugins/standard-transclusion/remarkStandardTransclusion.ts` - Imports from shared

## Test Results

- **218 tests passing** (12 files)
- TypeScript compilation passes with no errors
- New tests added: 19 tests across 2 new test files

## Notes

- The 6 "Unhandled Errors" in test output are pre-existing ES Module compatibility issues in jsdom environment (html-encoding-sniffer library), unrelated to these changes
- All new tests use `@vitest-environment node` directive to avoid this issue
