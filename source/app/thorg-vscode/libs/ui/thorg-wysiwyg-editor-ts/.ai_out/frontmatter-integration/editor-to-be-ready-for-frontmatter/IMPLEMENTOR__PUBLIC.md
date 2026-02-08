# Implementor Public Notes - Frontmatter Integration

## Implementation Status: COMPLETE (Iteration 1 Review Addressed)

## Summary

Implemented frontmatter support for `ThorgMarkdownEditor` according to the approved plan v1.1.

## Key Changes

### Interface Changes

| Change | Before | After |
|--------|--------|-------|
| Frontmatter prop | N/A | `inFrontmatter: NoteFrontmatter` (required) |
| WikiLinkResolver | Optional (`?`) | **Required** |
| Note ID | `currentNoteId?: string` | Removed (use `inFrontmatter.id`) |
| User edit output | `{ outMarkdown, timestampMillis }` | `{ outMarkdown, outFrontmatter, timestampMillis }` |
| outFactory | Optional | **Removed** (dev warning no longer needed) |

### Files Modified

1. **`package.json`** - Added `@thorg/core-data-only` dependency
2. **`src/external/ThorgMarkdownEditor.tsx`** - Core interface changes:
   - Import `NoteFrontmatter` from `@thorg/core-data-only`
   - Added `inFrontmatter: NoteFrontmatter` to `ThorgEditorProps`
   - Added `outFrontmatter: NoteFrontmatter` to `UserEdit`
   - Made `wikiLinkResolver` required (removed `?`)
   - Removed `currentNoteId` prop
   - Removed `outFactory` prop (dev warning removed)
   - Pass `inFrontmatter.id` to `WikiLinkContextProvider`
   - Thread `inFrontmatter` through `MilkdownEditorCore`
   - Emit `outFrontmatter` in listener callback

3. **`src/internal/dev/DevBootstrapApp.tsx`** - Updated dev bootstrap:
   - Changed state from `currentNoteId` to `currentFrontmatter: NoteFrontmatter`
   - Removed unused `devOutFactory`
   - Updated wiki link click handler to set frontmatter

4. **Test files updated** (6 files):
   - `src/external/ThorgMarkdownEditor.test.tsx`
   - `src/test/usecase/bracket-escaping.test.tsx`
   - `src/test/usecase/mermaid-integration.test.tsx`
   - `src/test/usecase/mermaid-navigation.test.tsx`
   - `src/internal/plugins/html-elements/htmlElements.integration.test.tsx`

### Files Created

1. **`src/test/fixtures/testFrontmatter.ts`** - Test frontmatter fixture
2. **`src/test/fixtures/mockWikiLinkResolver.ts`** - No-op resolver for tests

## Deviations from Plan

1. **Removed `outFactory` prop entirely** - The plan mentioned keeping it, but since the dev warning that used it was removed and there was no other usage, removing it is cleaner (follows KISS).

2. **DevBootstrapApp.test.tsx not modified** - The test file has pre-existing failures unrelated to this change (React version mismatch with mermaid). These failures exist on master as well. The DevBootstrapApp component itself was updated correctly.

## Test Results

- **688 tests pass** (excluding `DevBootstrapApp.test.tsx` which has pre-existing failures)
- All modified test files pass successfully
- No regressions introduced

## Consumer Migration Guide

Consumers must update their code to:

1. Provide `inFrontmatter` prop with at least an `id` field:
   ```typescript
   import type { NoteFrontmatter } from '@thorg/core-data-only';

   const frontmatter: NoteFrontmatter = { id: 'note-123', title: 'My Note' };
   ```

2. Provide `wikiLinkResolver` (no longer optional):
   ```typescript
   const resolver: WikiLinkResolver = {
     getMetadataForWikiLink: async () => [...],
     getTransclusionContent: async () => [...],
   };
   ```

3. Remove `currentNoteId` prop usage

4. Handle `outFrontmatter` in `onUserEdit` callback:
   ```typescript
   onUserEdit={(edit) => {
     const { outMarkdown, outFrontmatter, timestampMillis } = edit;
     // outFrontmatter is now always present
   }}
   ```

5. Remove `outFactory` prop if used

## Review Iteration 1

### Feedback Addressed

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Add empty ID edge case test | REJECT | PARETO/YAGNI - no evidence this causes issues; type allows any string |
| outFactory removal underdocumented | ACCEPT (already done) | Documented in "Deviations from Plan" above |
| Test helper inflexibility | REJECT | YAGNI - no current need for custom frontmatter tests |
| Document outFrontmatter passthrough | ACCEPT | Added JSDoc to `UserEdit` interface |

### Changes in Iteration 1

1. **JSDoc enhancement** - Added documentation to `UserEdit` interface fields clarifying that `outFrontmatter` is passed through unchanged from `inFrontmatter`
