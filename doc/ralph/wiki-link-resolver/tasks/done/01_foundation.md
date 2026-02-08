# Phase 01: Foundation

## Objective
Establish the type infrastructure needed by the server and client phases: move `Brand.ts` to the data-only package, introduce the `NotePath` branded type, add `path` to `WikiLinkMetadata`, and update all affected code. Also update CLAUDE.md auto_load with model layer guidance.

## Prerequisites
- None (first phase)

## Scope
### In Scope
- **Sub-step A (own commit):** Move `Brand.ts` from `thorg-core-shared-ts` to `thorg-core-data-only-ts`; update re-exports so `@thorg/core-shared` consumers are unaffected
- **Sub-step B:** Create `NotePath` branded type in `thorg-core-data-only-ts` with documentation
- **Sub-step C:** Add `path: NotePath` to `WikiLinkMetadata` interface
- **Sub-step D:** Update `DevWikiResolver` to populate `path` in test data
- **Sub-step E:** Update any test fixtures (e.g., tests constructing `WikiLinkMetadata`) to include `path`
- **Sub-step F:** Update CLAUDE.md auto_load file(s) with guidance that business logic belongs in the model layer, controllers are thin wrappers

### Out of Scope
- Server-side controller/model (Phase 02)
- TypeScript HTTP client implementation (Phase 03)

## Implementation Guidance

### Sub-step A: Move Brand.ts
- **Source:** `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/util/type/Brand.ts`
- **Destination:** `/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/` (find appropriate subdirectory or create `util/type/`)
- **Re-export:** Update `thorg-core-shared-ts` to re-export `Branded` from `@thorg/core-data-only` instead of defining it locally
- **Verify:** All existing imports via `@thorg/core-shared` still compile (e.g., `simpleTypes.ts` in `thorg-core-shared-ts`, `thorg-core-ts`)
- **IMPORTANT:** This sub-step should be its own IMPLEMENTOR/REVIEW cycle with its own commit

### Sub-step B: NotePath branded type
- **Location:** `thorg-core-data-only-ts`, near the wiki-link types
- **Definition:**
  ```typescript
  /**
   * Path to a note. The semantic meaning varies by context:
   * - **File system**: Absolute file path to the note file (e.g., `/home/user/vault/note.md`)
   * - **Web**: URL path to the note resource
   *
   * This is NOT a general-purpose file path type — it specifically represents
   * the location of a note within the system.
   */
  export type NotePath = Branded<string, 'NotePath'>;
  ```
- Export from the package's public API

### Sub-step C: Add path to WikiLinkMetadata
- **File:** `thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`
- Add `readonly path: NotePath` to the `WikiLinkMetadata` interface
- Document the field

### Sub-step D: Update DevWikiResolver
- **File:** `thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts`
- Add `path` to each `DevNote` entry and the `toMetadata` helper
- Use realistic file paths for test data (e.g., `/mock/vault/notename.md`)

### Sub-step E: Update test fixtures
- Search for all code constructing `WikiLinkMetadata` objects and add `path` field
- Files likely affected: `DevWikiResolver.test.ts`, `WikiLinkView.test.tsx`, `StandardTransclusionView` tests, `mockWikiLinkResolver.ts`

### Sub-step F: CLAUDE.md auto_load update
- Edit the appropriate file in `ai_input/memory/auto_load/` (likely `1_high_level.md` or create a new file)
- Add guidance: "Most new business logic should live in the **model** layer (`kernel/itnernalApi/` interfaces, `kernel/impl/internalApi/` implementations). Controllers in `controller/` are **thin wrappers** that route HTTP requests to model methods via `thorgKernel.api.*`."
- Regenerate CLAUDE.md by running `claude_md.generate.all_thorg`

## Acceptance Criteria
- [ ] `Brand.ts` no longer exists in `thorg-core-shared-ts` (moved to `thorg-core-data-only-ts`)
- [ ] Existing imports of `Branded` via `@thorg/core-shared` still compile
- [ ] `NotePath` type exists in `thorg-core-data-only-ts` with JSDoc explaining file path vs URL semantics
- [ ] `WikiLinkMetadata` interface has `readonly path: NotePath`
- [ ] `DevWikiResolver` returns `path` in metadata
- [ ] All tests pass (updated for new `path` field)
- [ ] CLAUDE.md auto_load updated with model layer guidance
- [ ] Sub-step A (Brand.ts move) has its own commit

## Notes
- The `Brand.ts` move is a refactoring step — no behavioral changes, just package reorganization.
- `NotePath` is intentionally NOT named `FilePath` or `AbsolutePath` (those already exist in `simpleTypes.ts`) — it represents a note's location which may be a file path or URL depending on context.
