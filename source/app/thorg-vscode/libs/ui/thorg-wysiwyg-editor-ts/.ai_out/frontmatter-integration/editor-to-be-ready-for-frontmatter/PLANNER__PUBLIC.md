# Plan Summary - Frontmatter Integration

## Status: Iteration 1 Complete - Ready for Final Review

## Plan Version: 1.1

## Overview

Add frontmatter support to `ThorgMarkdownEditor`, making it a first-class concept in the editor's API.

## Key Changes

| Change | Before | After |
|--------|--------|-------|
| Frontmatter prop | N/A | `inFrontmatter: NoteFrontmatter` (required) |
| WikiLinkResolver | Optional | **Required** |
| Note ID | `currentNoteId?: string` | `inFrontmatter.id` (removed separate prop) |
| User edit output | `{ outMarkdown, timestampMillis }` | `{ outMarkdown, outFrontmatter, timestampMillis }` |

## Breaking Changes

This is a **breaking change** for consumers. They must:
1. Provide `inFrontmatter` prop with at least an `id` field
2. Provide `wikiLinkResolver` (no longer optional)
3. Remove `currentNoteId` prop usage
4. Handle `outFrontmatter` in `onUserEdit` callback

## Iteration 1 Changes

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| Incomplete test file inventory | ACCEPT | Verified 6 test files need updates, not 4 |
| Remove NoteFrontmatter re-export | PARTIAL | Removed re-export, added JSDoc guidance |
| Merge Phases 2-4 | PARTIAL | Merged 2+3, kept phase 4 (now 3) separate for clarity |
| Single testHelpers.ts | REJECT | fixtures/ pattern scales better, follows SRP |

## Implementation Phases (v1.1)

1. **Add dependency** on `@thorg/core-data-only` for `NoteFrontmatter` type
2. **Update editor interfaces** - add `inFrontmatter`, `outFrontmatter`, make `wikiLinkResolver` required
3. **Wire internal context** - use `inFrontmatter.id` for loop detection
4. **Update tests** - all 8 test files must provide required props

## Files to Modify

### Core Files
- `src/external/ThorgMarkdownEditor.tsx` - Main component (Phases 2-3)
- `package.json` - Add dependency (Phase 1)

### Dev Files
- `src/internal/dev/DevBootstrapApp.tsx` - Update state management

### Test Files (8 total)
- `src/external/ThorgMarkdownEditor.test.tsx`
- `src/internal/dev/DevBootstrapApp.test.tsx`
- `src/test/usecase/bracket-escaping.test.tsx`
- `src/test/usecase/mermaid-integration.test.tsx`
- `src/test/usecase/mermaid-navigation.test.tsx`
- `src/internal/plugins/html-elements/htmlElements.integration.test.tsx`
- `src/internal/context/WikiLinkContext.test.tsx` (no changes needed)
- `src/internal/dev/DevVSCEditorEmulator.test.tsx` (no changes needed)

### New Test Fixtures
- `src/test/fixtures/testFrontmatter.ts`
- `src/test/fixtures/mockWikiLinkResolver.ts`

## Import Pattern for Consumers

Consumers should import `NoteFrontmatter` from the source package:
```typescript
import type { NoteFrontmatter } from '@thorg/core-data-only';
import { ThorgMarkdownEditor } from 'thorg-wysiwyg-editor-ts';
```

## Estimated Effort

Low complexity - primarily interface changes with straightforward prop threading.

## Related Files

- Full plan: `implementation_plan.md`
- Feedback response: `plan_feedback_response_1.md`
- Private notes: `PLANNER__PRIVATE.md`
