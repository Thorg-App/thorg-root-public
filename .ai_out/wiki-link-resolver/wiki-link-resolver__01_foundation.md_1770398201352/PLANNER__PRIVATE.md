# PLANNER Private Context -- Phase 01 Foundation

## Research Findings

### Brand.ts Re-export Chain (Current)
```
Brand.ts (defines Branded<T,B>)
  -> thorg-core-shared-ts/src/core/util/type/index.ts (export * from './Brand')
  -> thorg-core-shared-ts/src/core/util/index.ts (export * from './type')
  -> thorg-core-shared-ts/src/core/index.ts (export * from './util')
  -> thorg-core-shared-ts/src/index.ts (export * from './core')
  -> package '@thorg/core-shared'
```

### Consumers of Branded type
1. `thorg-core-shared-ts/src/core/util/data/simpleTypes.ts` -- relative import `from '../type'`
2. `thorg-core-ts/src/core/logging/sink/LogFileBaseName.ts` -- `from '@thorg/core-shared'`
3. `thorg-core-ts/src/core/configuration/simpleTypes.ts` -- `from '@thorg/core-shared'`
4. `thorg-core-ts/src/core/userIO/eula/version/EulaVersion.ts` -- `from '@thorg/core-shared'`

### WikiLinkMetadata Consumers (construct instances)
1. `DevWikiResolver.ts` -- `toMetadata()` method constructs objects
2. `WikiLinkView.test.tsx` -- test fixtures: SINGLE_NOTE_METADATA, MULTI_NOTE_METADATA, inline objects
3. `DevWikiResolver.test.ts` -- toEqual assertions with inline objects
4. `buildTabNotes.test.ts` -- `makeTransclusionNote` helper constructs metadata

### WikiLinkMetadata Consumers (type-only, NO instance construction)
1. `TabNote.ts` -- uses type in interface definitions
2. `WikiLinkView.tsx` -- uses type in component props/state
3. `mockWikiLinkResolver.ts` -- returns empty arrays only
4. `external/index.ts` -- re-exports the type
5. `renderEditorHelper.tsx` -- uses NO_OP resolver

### thorg-core-data-only-ts existing re-export via core-shared
`thorg-core-shared-ts/src/core/thorgClient/data/index.ts` already has `export * from '@thorg/core-data-only'`.
This means anything added to `@thorg/core-data-only` auto-appears in `@thorg/core-shared` for consumers going through the thorgClient/data path.

### Data-only package barrel chain
```
data/note/index.ts -> data/index.ts -> index.ts
data/wiki-link/index.ts -> data/index.ts -> index.ts
data/type/index.ts (NEW) -> data/index.ts -> index.ts (after update)
```

### Key Risks Identified
- None significant. The Brand.ts move is purely type-level (no runtime code).
- The re-export pattern is already used (core-shared re-exports core-data-only).
- All test fixture updates are mechanical (adding a field to object literals).

### Decisions Made
- Put Brand.ts in `data/type/` subdirectory (parallels existing `note/`, `wiki-link/` pattern)
- Put NotePath in `wiki-link-types.ts` (co-located with its primary consumer WikiLinkMetadata)
- DevNote.path stays as `string` (not NotePath) since it's an internal fixture type
- Use `/mock/<vaultName>/<target>.md` pattern for test paths
