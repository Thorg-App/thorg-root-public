# PLANNER Public Context -- Phase 01 Foundation

## Summary
Phase 01 establishes type infrastructure for the Wiki Link Resolver feature across 3 commits:

1. **Commit 1 (Sub-step A):** Move `Brand.ts` from `thorg-core-shared-ts` to `thorg-core-data-only-ts` with backward-compatible re-export.
2. **Commit 2 (Sub-steps B-E):** Add `NotePath` branded type, extend `WikiLinkMetadata` with `path: NotePath`, update `DevWikiResolver` and all test fixtures.
3. **Commit 3 (Sub-step F):** Add model layer guidance to CLAUDE.md auto_load.

## Key Decisions
- `Brand.ts` goes in `thorg-core-data-only-ts/src/data/type/` (new directory, follows existing pattern).
- `NotePath` is defined in `wiki-link-types.ts` alongside `WikiLinkMetadata` (its primary consumer).
- `DevNote.path` is `string`; branding to `NotePath` happens in `toMetadata()`.
- Mock paths use `/mock/<vaultName>/<target>.md` pattern.
- `thorg-core-shared-ts` re-exports `Branded` via `export type { Branded } from '@thorg/core-data-only'`.

## Files to Create
- `thorg-core-data-only-ts/src/data/type/Brand.ts`
- `thorg-core-data-only-ts/src/data/type/index.ts`

## Files to Modify
- `thorg-core-data-only-ts/src/data/index.ts` (add type barrel)
- `thorg-core-shared-ts/src/core/util/type/Brand.ts` (replace with re-export)
- `thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts` (add NotePath + path field)
- `thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts` (add path to DevNote + DEV_NOTES + toMetadata)
- `DevWikiResolver.test.ts` (update expected metadata in assertions)
- `WikiLinkView.test.tsx` (update all WikiLinkMetadata fixtures)
- `buildTabNotes.test.ts` (update makeTransclusionNote helper)
- `ai_input/memory/auto_load/1_high_level.md` (add model layer guidance)

## Risks
- None significant. Pure type-level and test fixture changes. No behavioral changes.

## Dependencies
- None (first phase).
