# IMPLEMENTOR Public Context -- Sub-steps A through E

## Status: COMPLETE (Sub-steps A, B, C, D, E all done)

## Sub-step A Summary (Commit 1 -- already committed)
Moved `Brand.ts` (containing the `Branded<T, B>` type utility) from `thorg-core-shared-ts` to `thorg-core-data-only-ts`. The original file in `thorg-core-shared-ts` was replaced with a re-export shim (`export type { Branded } from '@thorg/core-data-only'`), ensuring all existing consumers are unaffected.

## Sub-steps B-E Summary (ready for Commit 2)

### Sub-step B: Created NotePath branded type
- **File**: `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`
- Added `NotePath = Branded<string, 'NotePath'>` with JSDoc explaining it represents a note's location (file path or URL), NOT a general-purpose file path.
- Imported `Branded` from the local `../type` barrel (created in Sub-step A).

### Sub-step C: Added path to WikiLinkMetadata
- **File**: `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`
- Added `readonly path: NotePath` field to `WikiLinkMetadata` interface.
- Updated JSDoc to reflect navigation purpose.

### Sub-step D: Updated DevWikiResolver
- **File**: `source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts`
- Added `readonly path: string` to `DevNote` interface (string, not branded -- branded at boundary).
- Added `path` to all 13 `DEV_NOTES` entries using `/mock/<vaultName>/<target>.md` pattern.
- Updated `toMetadata()` to include `path: note.path as NotePath`.

### Sub-step E: Updated test fixtures
- **DevWikiResolver.test.ts**: Added `expectedPath` to data-driven test cases, updated all `toEqual()` assertions.
- **WikiLinkView.test.tsx**: Updated all `WikiLinkMetadata` fixture constants and inline constructions (5 locations).
- **buildTabNotes.test.ts**: Updated `makeTransclusionNote` helper with `path` field.
- **mockWikiLinkResolver.ts**: No change needed (returns empty arrays).

## Files modified (Sub-steps B-E)
| File | Change |
|------|--------|
| `thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts` | Added `NotePath` type + `path` field to `WikiLinkMetadata` |
| `thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts` | Added `path` to `DevNote` + `DEV_NOTES` + `toMetadata()` |
| `thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.test.ts` | Added `path` to expected metadata in assertions |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.test.tsx` | Added `path` to all `WikiLinkMetadata` fixtures |
| `thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/buildTabNotes.test.ts` | Added `path` to `makeTransclusionNote` helper |

## Verification results
- Full compilation (`./compile.sh`): PASSED
- All tests (`npm run test`): 845/846 passed. Single failure is a pre-existing SSE integration test (`ThorgSSEClient.eventDelivery.integtest.ts`) that requires a running server -- completely unrelated to these changes. Same failure count as before Sub-step A.

## Deviations from plan
None.

## Ready for commit
Changes are ready to be committed by TOP_LEVEL_AGENT. No commit was made by IMPLEMENTOR as instructed.

## Sub-step F Summary (CLAUDE.md auto_load update)

### What was done
- Added a new subsection **"Model Layer for Business Logic"** to `ai_input/memory/auto_load/1_high_level.md` under "High level principles".
- The guidance states: most new business logic belongs in the model layer (`kernel/internalApi/` interfaces, `kernel/impl/internalApi/` implementations); controllers in `controller/` are thin wrappers routing HTTP requests to model methods via `thorgKernel.api.*`.
- Ran `claude_md.generate.all_thorg` (via `CLAUDE.generate.sh`) to regenerate all three CLAUDE.md files (THORG_ROOT, KOTLIN_MP_ROOT, VSCODE_ROOT).

### Files modified
| File | Change |
|------|--------|
| `ai_input/memory/auto_load/1_high_level.md` | Added "Model Layer for Business Logic" subsection |
| `CLAUDE.md` | Regenerated (now includes model layer guidance) |
| `source/libraries/kotlin-mp/CLAUDE.md` | Regenerated (deep memory pointers) |
| `source/app/thorg-vscode/CLAUDE.md` | Regenerated (deep memory pointers) |

### Verification
- Confirmed the new guidance appears in the regenerated `CLAUDE.md` at line 38-39.
- Generation script exited with code 0, all three CLAUDE.md files regenerated successfully.

### Deviations from plan
None.

### Ready for commit
Changes are ready to be committed by TOP_LEVEL_AGENT. No commit was made by IMPLEMENTOR as instructed.
