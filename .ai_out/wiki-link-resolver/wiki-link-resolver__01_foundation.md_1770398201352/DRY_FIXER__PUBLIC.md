# DRY_FIXER Report -- Phase 01 Foundation

## Status: COMPLETE

## Files Examined
1. `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/type/Brand.ts`
2. `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/type/index.ts`
3. `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/index.ts`
4. `source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`
5. `source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/util/type/Brand.ts`
6. `source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts`
7. `source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.test.ts`
8. `source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/wiki-link/WikiLinkView.test.tsx`
9. `source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/standard-transclusion/buildTabNotes.test.ts`
10. `ai_input/memory/auto_load/1_high_level.md`

## Knowledge Duplication Found: 1 Instance

### 1. Mock path derivation formula repeated 13 times in `DEV_NOTES`

**File**: `source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/dev/DevWikiResolver.ts`

**The duplicated knowledge**: Every `DevNote` entry in `DEV_NOTES` had a `path` field that followed the exact same derivation: `/mock/${vaultName}/${target}.md`. This formula was copy-pasted as a hardcoded string literal 13 times (once per note entry). If the mock path convention ever changed (e.g., to `/dev/notes/${vaultName}/${target}.md`), all 13 entries would need to change together -- a hallmark of knowledge duplication.

**Fix applied**: Extracted a `mockNotePath(vaultName, target)` helper function that encodes the path derivation rule once. All 13 entries now call this function instead of embedding the formula as a string literal.

Before:
```typescript
path: '/mock/default-vault/welcome.md',
```

After:
```typescript
/** Derives the mock file path for a dev note from its vault and target name. */
function mockNotePath(vaultName: string, target: string): string {
  return `/mock/${vaultName}/${target}.md`;
}

// ...
path: mockNotePath('default-vault', 'welcome'),
```

## Items Examined and Confirmed as NOT Knowledge Duplication

### `vaultName` on both `WikiLinkMetadata` and `NoteContent`
Both interfaces have a `readonly vaultName: string` field with identical JSDoc. These represent **different knowledge**: `WikiLinkMetadata.vaultName` serves link display and vault identification, while `NoteContent.vaultName` serves the content rendering context. They could diverge independently (e.g., in a cross-vault content caching scenario). The test that asserts they are consistent (`note.metadata.vaultName === note.content.vaultName`) is a behavioral assertion about the current resolver contract, not a sign of duplication.

### Barrel file re-exports (`index.ts` files)
Intentional barrel pattern for clean import paths. Not duplication.

### `Brand.ts` re-export shim in `thorg-core-shared-ts`
Intentional backward-compatibility shim (`export type { Branded } from '@thorg/core-data-only'`). The original was moved; the shim ensures existing consumers are unaffected. Not duplication.

### `as NotePath` casts across test files
Required by the branded type pattern. Each test file casts string literals to `NotePath` for its own fixture data. These are independent test fixtures with different values serving different test scenarios. Not knowledge duplication.

### Mock path pattern in `buildTabNotes.test.ts` vs `DEV_NOTES`
The `makeTransclusionNote` helper in `buildTabNotes.test.ts` uses `/mock/${vaultName}/${id}.md` (note: `id`, not `target`). This is a different convention from `DEV_NOTES` which uses the target/key name. They serve different test contexts (unit test fixtures vs dev mock database) and would change independently. Not knowledge duplication.

### Test data across different test files
`WikiLinkView.test.tsx`, `DevWikiResolver.test.ts`, and `buildTabNotes.test.ts` each define their own test fixtures with `WikiLinkMetadata` objects. While structurally similar, each file's fixtures are scoped to its own test scenarios and would change independently. Not knowledge duplication.

## Verification
- All 43 `DevWikiResolver.test.ts` tests: PASSED
- All 34 `WikiLinkView.test.tsx` tests: PASSED
- All 19 `buildTabNotes.test.ts` tests: PASSED
