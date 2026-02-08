# Phase 01: Foundation -- Implementation Plan

## 1. Problem Understanding

### Goal
Establish the type infrastructure for the Wiki Link Resolver feature:
- Move `Brand.ts` to the `thorg-core-data-only-ts` package so branded types can be defined in the data-only layer.
- Introduce a `NotePath` branded type for note locations.
- Add `path: NotePath` to the `WikiLinkMetadata` interface.
- Update all consumers (DevWikiResolver, test fixtures) for the new field.
- Update CLAUDE.md auto_load with model layer guidance.

### Key Constraints
- Sub-step A (Brand.ts move) MUST be its own commit.
- Sub-steps B-E can be one commit.
- Sub-step F is another commit.
- `NotePath` is NOT `FilePath` or `AbsolutePath` -- it represents a note's location (file path on disk, or URL in web context).
- Re-exports must preserve backward compatibility for all `@thorg/core-shared` consumers.
- `thorg-core-data-only-ts` is DATA-ONLY: no logic, no functions, no side effects.

### Assumptions
- No external consumers of `@thorg/core-data-only` or `@thorg/core-shared` beyond this monorepo.
- The `Branded` type is purely a type-level construct (no runtime code), so moving it to data-only is appropriate.
- The `DevNote` interface in `DevWikiResolver.ts` will also need a `path` field added.

---

## 2. High-Level Architecture

### Current State (Brand.ts)
```
Brand.ts defines: Branded<T, B>
  Location: thorg-core-shared-ts/src/core/util/type/Brand.ts
  Barrel chain: Brand.ts -> type/index.ts -> util/index.ts -> core/index.ts -> index.ts
  Consumers import from: '@thorg/core-shared'
    - simpleTypes.ts (thorg-core-shared-ts) -- uses relative import '../type'
    - LogFileBaseName.ts (thorg-core-ts) -- imports from '@thorg/core-shared'
    - simpleTypes.ts (thorg-core-ts) -- imports from '@thorg/core-shared'
    - EulaVersion.ts (thorg-core-ts) -- imports from '@thorg/core-shared'
```

### Target State (Brand.ts)
```
Brand.ts defines: Branded<T, B>
  Location: thorg-core-data-only-ts/src/data/type/Brand.ts
  Barrel chain (data-only): Brand.ts -> type/index.ts -> data/index.ts -> index.ts
  Barrel chain (core-shared re-export): thorg-core-shared-ts re-exports from '@thorg/core-data-only'
  All existing consumers import from '@thorg/core-shared' unchanged.
  New consumers in data-only can import directly.
```

### Data Flow for NotePath
```
WikiLinkMetadata (in thorg-core-data-only-ts):
  { title, id, vaultName, path: NotePath }
       |
       v
DevWikiResolver populates path from DevNote.path
       |
       v
All test fixtures updated with path field
```

---

## 3. Implementation Phases

### COMMIT 1: Sub-step A -- Move Brand.ts to thorg-core-data-only-ts

**Goal:** Relocate `Brand.ts` from `thorg-core-shared-ts` to `thorg-core-data-only-ts` while maintaining backward compatibility.

**Components Affected:**
- `thorg-core-data-only-ts` (new file + barrel updates)
- `thorg-core-shared-ts` (remove original, update to re-export)

**Key Steps:**

1. **Create the type directory in data-only package:**
   - Create directory: `thorg-core-data-only-ts/src/data/type/`
   - This follows the existing pattern where `data/` contains subdirectories like `note/` and `wiki-link/`.

2. **Copy Brand.ts to its new location:**
   - Source: `/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/util/type/Brand.ts`
   - Destination: `/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/type/Brand.ts`
   - Content remains identical.

3. **Create barrel file for the new type directory:**
   - File: `thorg-core-data-only-ts/src/data/type/index.ts`
   - Content: `export * from './Brand';`

4. **Update data-only barrel to export the new type directory:**
   - File: `thorg-core-data-only-ts/src/data/index.ts`
   - Add: `export * from './type';` (alongside existing `export * from './note';` and `export * from './wiki-link';`)

5. **Update thorg-core-shared-ts to re-export Branded from data-only:**
   - File: `thorg-core-shared-ts/src/core/util/type/Brand.ts`
   - Replace the current content (local definition) with a re-export:
     ```typescript
     export type { Branded } from '@thorg/core-data-only';
     ```
   - The barrel file `thorg-core-shared-ts/src/core/util/type/index.ts` stays as `export * from './Brand';` -- no change needed.

6. **Update simpleTypes.ts relative import:**
   - File: `thorg-core-shared-ts/src/core/util/data/simpleTypes.ts`
   - Current: `import { Branded } from '../type';` (relative import to local Brand.ts)
   - This still works because `../type/index.ts` still exports `Branded` (now re-exported from `@thorg/core-data-only`).
   - **No change needed** -- the relative import resolves through the same barrel.

**Verification:**
- Run `npm run compile:core` (or `./compile.sh`) to confirm all TypeScript compiles.
- Run `npm run test:core` to confirm no regressions.
- Verify these files still compile without changes:
  - `thorg-core-ts/src/core/logging/sink/LogFileBaseName.ts` (imports `Branded` from `@thorg/core-shared`)
  - `thorg-core-ts/src/core/configuration/simpleTypes.ts` (imports `Branded` from `@thorg/core-shared`)
  - `thorg-core-ts/src/core/userIO/eula/version/EulaVersion.ts` (imports `Branded` from `@thorg/core-shared`)
  - `thorg-core-shared-ts/src/core/util/data/simpleTypes.ts` (imports `Branded` from `'../type'`)

**Commit message pattern:** `[Refactor] Move Brand.ts from thorg-core-shared-ts to thorg-core-data-only-ts`

---

### COMMIT 2: Sub-steps B-E -- NotePath type, WikiLinkMetadata update, DevWikiResolver + test fixtures

**Goal:** Add the `NotePath` branded type, extend `WikiLinkMetadata` with `path`, and update all consumers.

#### Sub-step B: Create NotePath branded type

**File:** `/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`

**Key Steps:**

1. Add import for `Branded` at the top of `wiki-link-types.ts`:
   ```typescript
   import type { Branded } from '../type';
   ```

2. Add `NotePath` type definition before `WikiLinkMetadata` (logically grouped with the wiki-link types since its primary consumer is `WikiLinkMetadata`):
   ```typescript
   /**
    * Path to a note. The semantic meaning varies by context:
    * - **File system**: Absolute file path to the note file (e.g., `/home/user/vault/note.md`)
    * - **Web**: URL path to the note resource
    *
    * This is NOT a general-purpose file path type -- it specifically represents
    * the location of a note within the system.
    */
   export type NotePath = Branded<string, 'NotePath'>;
   ```

**Verification:** `NotePath` is automatically exported through the existing barrel chain:
`wiki-link-types.ts` -> `wiki-link/index.ts` -> `data/index.ts` -> `index.ts`

No barrel file changes needed for this sub-step.

#### Sub-step C: Add path to WikiLinkMetadata

**File:** `/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`

**Key Steps:**

1. Add `path` field to `WikiLinkMetadata` interface:
   ```typescript
   export interface WikiLinkMetadata {
     /** Display title for the note */
     readonly title: string;
     /** Unique note identifier (used for loop detection) */
     readonly id: string;
     /** Human-readable vault name identifying which vault the note belongs to */
     readonly vaultName: string;
     /** Location of the note (absolute file path on disk, or URL in web context) */
     readonly path: NotePath;
   }
   ```

2. Update JSDoc on `WikiLinkMetadata` to mention `path`:
   ```typescript
   /**
    * Metadata for a note resolved from a wiki link.
    * Used for display (title), navigation (path), loop detection (id),
    * and vault identification (vaultName).
    */
   ```

#### Sub-step D: Update DevWikiResolver

**File:** `/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts`

**Key Steps:**

1. Add import for `NotePath`:
   ```typescript
   import type { WikiLinkTarget, WikiLinkMetadata, TransclusionNote, WikiLinkResolver, NotePath } from '@thorg/core-data-only';
   ```

2. Add `path` field to `DevNote` interface:
   ```typescript
   export interface DevNote {
     readonly id: string;
     readonly title: string;
     readonly vaultName: string;
     readonly path: string;
     readonly content: string;
   }
   ```
   Note: `DevNote.path` is `string` (not `NotePath`) because `DevNote` is an internal fixture type, not a domain contract. The branding is applied when mapping to `WikiLinkMetadata` in `toMetadata()`.

3. Add `path` to every entry in `DEV_NOTES`. Use mock file paths following the pattern `/mock/<vaultName>/<target>.md`:

   | Note target | Path value |
   |---|---|
   | `html-elements-test` | `/mock/default-vault/html-elements-test.md` |
   | `welcome` | `/mock/default-vault/welcome.md` |
   | `getting-started` | `/mock/default-vault/getting-started.md` |
   | `features` | `/mock/default-vault/features.md` |
   | `tips-and-tricks` | `/mock/default-vault/tips-and-tricks.md` |
   | `loop-test-a` | `/mock/default-vault/loop-test-a.md` |
   | `loop-test-b` | `/mock/default-vault/loop-test-b.md` |
   | `deep-nest` | `/mock/default-vault/deep-nest.md` |
   | `self-reference` | `/mock/default-vault/self-reference.md` |
   | `shared-concept` (work) | `/mock/work-vault/shared-concept.md` |
   | `shared-concept` (personal) | `/mock/personal-vault/shared-concept.md` |
   | `multi-with-loop` (vault-a) | `/mock/vault-a/multi-with-loop.md` |
   | `multi-with-loop` (vault-b) | `/mock/vault-b/multi-with-loop.md` |

4. Update `toMetadata()` to include `path`:
   ```typescript
   private toMetadata(note: DevNote): WikiLinkMetadata {
     return {
       title: note.title,
       id: note.id,
       vaultName: note.vaultName,
       path: note.path as NotePath,
     };
   }
   ```

#### Sub-step E: Update test fixtures

The following files construct `WikiLinkMetadata` objects and need the `path` field added.

**File 1: WikiLinkView.test.tsx**
Path: `/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.test.tsx`

Add `NotePath` to the import. Update all inline `WikiLinkMetadata` constructions:

- `SINGLE_NOTE_METADATA` (line 17-21): Add `path: '/mock/default-vault/welcome.md' as NotePath`
- `MULTI_NOTE_METADATA` (line 23-26): Add `path` to each entry
- Line 395: `{ title: 'Test', id: 'note-001', vaultName: 'default-vault' }` -- add `path`
- Line 438: `{ title: 'My Note', id: 'n1', vaultName: 'work-vault' }` -- add `path`
- Line 512: `{ title: 'Test', id: 'note-001', vaultName: 'default-vault' }` -- add `path`

**File 2: DevWikiResolver.test.ts**
Path: `/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.test.ts`

Update all `toEqual()` assertions that check metadata objects AND the data-driven test case structure:

- Lines 17-27: The `singleVaultTestCases` array needs an `expectedPath` field added to each test case entry (matching the pattern `/mock/<vaultName>/<target>.md`)
- Line 35: Single-vault `toEqual()` -- include `path: expectedPath` in the expected object
- Lines 52-56: Multi-vault `shared-concept` first entry -- add `path: '/mock/work-vault/shared-concept.md' as NotePath`
- Lines 62-66: Multi-vault `shared-concept` second entry -- add `path: '/mock/personal-vault/shared-concept.md' as NotePath`
- Lines 76-79: Multi-vault `multi-with-loop` -- add `path` to both entries in the array
- Lines 124-128: Transclusion `welcome` metadata assertion -- add `path: '/mock/default-vault/welcome.md' as NotePath`

NOTE: Tests using `.toBe()` on individual fields (e.g., lines 99-102) do NOT need updates -- they check individual properties and will not fail from adding a new field.

Add `NotePath` to imports at the top of the file.

**File 3: buildTabNotes.test.ts**
Path: `/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/buildTabNotes.test.ts`

Update `makeTransclusionNote` helper to include `path`:
```typescript
function makeTransclusionNote(id: string, vaultName: string, content: string): TransclusionNote {
  return {
    metadata: { id, title: `Title for ${id}`, vaultName, path: `/mock/${vaultName}/${id}.md` as NotePath },
    content: { rawMarkdownWithoutFrontmatter: content, vaultName },
  };
}
```

Add `NotePath` to imports.

**File 4: mockWikiLinkResolver.ts**
Path: `/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/fixtures/mockWikiLinkResolver.ts`

NO CHANGE NEEDED. The `NO_OP_WIKI_LINK_RESOLVER` returns empty arrays `[]`, so it never constructs a `WikiLinkMetadata` object.

**File 5: renderEditorHelper.tsx**
Path: `/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/test/fixtures/renderEditorHelper.tsx`

NO CHANGE NEEDED. It uses `NO_OP_WIKI_LINK_RESOLVER` which returns empty arrays.

**Verification:**
- Run `./compile.sh` to confirm TypeScript compilation.
- Run `npm run test` to confirm all tests pass with the new `path` field.
- Specifically verify:
  - `DevWikiResolver.test.ts` -- all data-driven tests pass with updated expected objects
  - `WikiLinkView.test.tsx` -- all fixture constructions compile
  - `buildTabNotes.test.ts` -- `makeTransclusionNote` compiles with `path`

**Commit message pattern:** `[Feature] Add NotePath branded type and path field to WikiLinkMetadata`

---

### COMMIT 3: Sub-step F -- Update CLAUDE.md auto_load

**Goal:** Add guidance that business logic belongs in the model layer; controllers are thin wrappers.

**File to edit:** `/usr/local/workplace/mirror/thorg-root-mirror-3/ai_input/memory/auto_load/1_high_level.md`

**Key Steps:**

1. Add a new section to `1_high_level.md` (or create a new numbered auto_load file if preferred for separation of concerns). The content should convey:
   - Most new business logic should live in the **model** layer (`kernel/internalApi/` interfaces, `kernel/impl/internalApi/` implementations).
   - Controllers in `controller/` are **thin wrappers** that route HTTP requests to model methods via `thorgKernel.api.*`.
   - This keeps logic testable without HTTP infrastructure.

2. Regenerate CLAUDE.md:
   ```bash
   claude_md.generate.all_thorg
   ```
   If the generator script is not available in this environment, note this as a manual step.

**Verification:**
- Confirm the auto_load file has the new content.
- Confirm regenerated `CLAUDE.md` includes the new guidance.

**Commit message pattern:** `[Docs] Add model layer guidance to CLAUDE.md auto_load`

---

## 4. Technical Considerations

### Re-export Pattern for Brand.ts (Sub-step A)
The critical aspect is ensuring backward compatibility. The approach is:
- `thorg-core-data-only-ts` becomes the **source of truth** for `Branded<T, B>`.
- `thorg-core-shared-ts` re-exports it via `export type { Branded } from '@thorg/core-data-only'`.
- All existing consumers importing from `@thorg/core-shared` are unaffected because the barrel chain still resolves `Branded`.

Using `export type` (rather than `export`) is correct here because `Branded` is a pure type alias with no runtime value.

### Internal import in simpleTypes.ts
`thorg-core-shared-ts/src/core/util/data/simpleTypes.ts` uses a relative import: `import { Branded } from '../type'`. This import resolves to `thorg-core-shared-ts/src/core/util/type/index.ts`, which after our change re-exports `Branded` from `@thorg/core-data-only`. Since `thorg-core-shared-ts` already depends on `@thorg/core-data-only` (visible in `package.json` and `tsconfig.json` references), this will compile without issues.

### NotePath vs existing path types
`simpleTypes.ts` in `thorg-core-shared-ts` already defines `AbsolutePath = Branded<string, 'Path'>`. `NotePath` is intentionally distinct:
- `AbsolutePath` is a general OS file system path.
- `NotePath` is semantically a "note location" which could be a file path OR a URL.
- They have different brand strings (`'Path'` vs `'NotePath'`), so they are NOT assignable to each other, which is correct.

### DevNote.path as string vs NotePath
`DevNote` is an internal test fixture interface, not a domain contract. Using `string` for `DevNote.path` and casting to `NotePath` in `toMetadata()` is appropriate:
- `DevNote` is only used in `DevWikiResolver.ts` for development testing.
- The cast `as NotePath` happens at the boundary when mapping to the domain type.
- This avoids polluting test fixture code with branded types.

---

## 5. Testing Strategy

### Tests that need updates (Sub-step E)
| File | Change |
|------|--------|
| `DevWikiResolver.test.ts` | Add `path` to all `toEqual()` expected metadata objects |
| `WikiLinkView.test.tsx` | Add `path` to all `WikiLinkMetadata` fixture constructions |
| `buildTabNotes.test.ts` | Add `path` to `makeTransclusionNote` helper |

### Tests that need NO changes
| File | Reason |
|------|--------|
| `mockWikiLinkResolver.ts` | Returns empty arrays, never constructs `WikiLinkMetadata` |
| `renderEditorHelper.tsx` | Uses `NO_OP_WIKI_LINK_RESOLVER` |
| `ThorgMarkdownEditor.test.tsx` | Uses `NO_OP_WIKI_LINK_RESOLVER` |

### Verification commands
```bash
# After Sub-step A (commit 1):
cd /source/app/thorg-vscode && ./compile.sh

# After Sub-steps B-E (commit 2):
cd /source/app/thorg-vscode && ./compile.sh && npm run test
```

### Edge cases
- Ensure `Branded` type re-export works with `export type` (TypeScript isolatedModules compatibility).
- Ensure that the `as NotePath` cast pattern works for test fixtures (TypeScript should accept `string as NotePath`).

---

## 6. Open Questions / Decisions Needed

None. All requirements have been clarified in the spec and task files.

---

## 7. Files Summary

### Files to CREATE
| File | Purpose |
|------|---------|
| `thorg-core-data-only-ts/src/data/type/Brand.ts` | Branded type utility (moved from core-shared) |
| `thorg-core-data-only-ts/src/data/type/index.ts` | Barrel for type directory |

### Files to MODIFY
| File | Change |
|------|--------|
| `thorg-core-data-only-ts/src/data/index.ts` | Add `export * from './type'` |
| `thorg-core-shared-ts/src/core/util/type/Brand.ts` | Replace definition with re-export from `@thorg/core-data-only` |
| `thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts` | Add `NotePath` type + `path` field to `WikiLinkMetadata` |
| `thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts` | Add `path` to `DevNote` + `DEV_NOTES` + `toMetadata()` |
| `thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.test.ts` | Add `path` to expected metadata in assertions |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.test.tsx` | Add `path` to all `WikiLinkMetadata` fixtures |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/buildTabNotes.test.ts` | Add `path` to `makeTransclusionNote` helper |
| `ai_input/memory/auto_load/1_high_level.md` (or new file) | Add model layer guidance |

### Files to DELETE
None. `Brand.ts` at the old location is replaced with a re-export, not deleted.

### Files NOT touched (verified no change needed)
| File | Reason |
|------|--------|
| `thorg-core-shared-ts/src/core/util/type/index.ts` | Already exports `* from './Brand'` -- still works |
| `thorg-core-shared-ts/src/core/util/data/simpleTypes.ts` | Relative import `'../type'` resolves via re-export |
| `thorg-core-ts/src/core/logging/sink/LogFileBaseName.ts` | Imports from `@thorg/core-shared` -- still works |
| `thorg-core-ts/src/core/configuration/simpleTypes.ts` | Imports from `@thorg/core-shared` -- still works |
| `thorg-core-ts/src/core/userIO/eula/version/EulaVersion.ts` | Imports from `@thorg/core-shared` -- still works |
| `thorg-wysiwyg-editor-ts/src/test/fixtures/mockWikiLinkResolver.ts` | Returns `[]`, no metadata construction |
| `thorg-wysiwyg-editor-ts/src/test/fixtures/renderEditorHelper.tsx` | Uses `NO_OP_WIKI_LINK_RESOLVER` |
| `thorg-wysiwyg-editor-ts/src/external/ThorgMarkdownEditor.test.tsx` | Uses `NO_OP_WIKI_LINK_RESOLVER` |
| `thorg-wysiwyg-editor-ts/src/external/index.ts` | Re-exports from `@thorg/core-data-only` -- `NotePath` auto-exported |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/TabNote.ts` | Uses `WikiLinkMetadata` type but does not construct instances |

---

## Absolute File Paths Reference

All paths are relative to the repo root `/usr/local/workplace/mirror/thorg-root-mirror-3/`:

```
# Brand.ts (source - to be replaced with re-export)
source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/util/type/Brand.ts

# Brand.ts (new home)
source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/type/Brand.ts

# New barrel
source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/type/index.ts

# Existing barrel (needs update)
source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/index.ts

# Wiki link types (NotePath + WikiLinkMetadata update)
source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts

# DevWikiResolver (path field)
source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts

# Test files to update
source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.test.ts
source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.test.tsx
source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/buildTabNotes.test.ts

# CLAUDE.md auto_load
ai_input/memory/auto_load/1_high_level.md
```

---

## Plan Review

### Executive Summary
This is a well-structured, thorough plan for a straightforward type-infrastructure task. The plan correctly identifies all affected files, handles the re-export pattern properly, and maintains backward compatibility. Two minor inaccuracies were corrected inline. No architectural or approach changes needed.

### Critical Issues (BLOCKERS)
None.

### Major Concerns
None.

### Minor Issues (corrected inline)

1. **Inaccurate directory pattern reference (corrected):** The plan originally stated `data/` contains subdirectories `note/`, `wiki-link/`, `theme/`. In reality, `theme/` is at `src/theme/` (sibling of `data/`), not `src/data/theme/`. Corrected to only reference `note/` and `wiki-link/`.

2. **Incomplete test update instructions for DevWikiResolver.test.ts (corrected):** The original plan only listed `toEqual()` assertion lines but omitted that the `singleVaultTestCases` data-driven test case array (lines 17-27) also needs an `expectedPath` field added. This was the most likely spot for an implementor to miss. Added explicit instruction and clarified that `.toBe()` field-level assertions (lines 99-102) do NOT need changes.

### Simplification Opportunities (PARETO)
None identified. The plan is already lean -- pure type additions and fixture updates, no over-engineering.

### Minor Suggestions

1. **Acceptance criteria wording vs plan:** The task file's acceptance criterion states "Brand.ts no longer exists in thorg-core-shared-ts (moved to thorg-core-data-only-ts)". The plan correctly replaces Brand.ts content with a re-export rather than deleting it. The file still exists at the old location. This is the right approach (backward compat), but the implementor should be aware the acceptance criterion's wording is slightly misleading -- the *definition* no longer exists there, but the *file* does (as a re-export shim). No action needed; just flagging for awareness.

2. **`export * from './Brand'` barrel after change:** After replacing Brand.ts content with `export type { Branded } from '@thorg/core-data-only'`, the barrel `type/index.ts` still does `export * from './Brand'`. This works correctly -- `export *` picks up the re-exported `Branded` type. No issue, just confirming the chain is verified.

3. **`data-only` top-level barrel:** `src/index.ts` exports `'./data'` and `'./theme'`. The `type` barrel addition is under `data/`, so it chains through `data/index.ts` -> `src/index.ts`. Verified correct.

### Strengths
- Thorough file-by-file analysis with explicit "NO CHANGE NEEDED" explanations for unaffected files
- Clear commit boundary strategy matching the task requirements
- Correct identification that `declare const __brand: unique symbol` does not emit runtime code, making Brand.ts appropriate for the data-only package
- Good technical reasoning for `DevNote.path` as `string` vs `NotePath` (branding at the boundary)
- Complete mock path table for all 13 DEV_NOTES entries
- Verified `@thorg/core-shared` dependency on `@thorg/core-data-only` in package.json

### Verdict
- [x] APPROVED WITH MINOR REVISIONS (applied inline)
- PLAN_ITERATION can be SKIPPED. The inline corrections are sufficient.
