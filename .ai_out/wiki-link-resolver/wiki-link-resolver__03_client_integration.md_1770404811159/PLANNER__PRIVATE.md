# PLANNER Private Context -- Phase 03: Client Integration

## Key Files Read During Planning

### Reference Patterns (existing code)
- **VaultThorgServerClient.ts** (interface): `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/VaultThorgServerClient.ts`
- **VaultThorgServerClientImpl.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.ts`
- **VaultThorgServerClientImpl.test.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/VaultThorgServerClientImpl.test.ts`
- **MarkdownEditorThorgServerClient.ts** (interface + inline DTOs): `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/MarkdownEditorThorgServerClient.ts`
- **MarkdownEditorThorgServerClientImpl.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/MarkdownEditorThorgServerClientImpl.ts`
- **ThorgServerClient.ts** (interface): `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
- **ThorgServerClientImpl.ts** (L0 + L1): `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

### Domain Types
- **wiki-link-types.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/wiki-link/wiki-link-types.ts`
- **Brand.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-data-only-ts/src/data/type/Brand.ts`

### Server DTOs (Kotlin)
- **WikiLinkResolverApiRequest.kt**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vsc/WikiLinkResolverApiRequest.kt`
- **WikiLinkResolverMetadataApiResponse.kt**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/WikiLinkResolverMetadataApiResponse.kt`
- **WikiLinkResolverTransclusionApiResponse.kt**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/WikiLinkResolverTransclusionApiResponse.kt`

### Server Constants
- **ThorgServerConstants.kt** (lines 327-338): `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`

### Barrel Exports
- **thorgClient/index.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/index.ts`
- **thorgClient/impl/index.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/impl/index.ts`
- **thorgClient/data/index.ts**: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/data/index.ts`

## Verified URL Paths
From ThorgServerConstants.kt:
- `VSC.PATH_PREFIX = "/vsc/api"`
- `VSC.PerView.PATH = "/vsc/api/per-view"`
- `WikiLinkResolver.PATH = "/vsc/api/per-view/wiki-link-resolver"`
- Metadata suffix: `"/metadata"`
- Transclusion suffix: `"/transclusion-content"`

For TS client (no leading slash per convention):
- `'vsc/api/per-view/wiki-link-resolver/metadata'`
- `'vsc/api/per-view/wiki-link-resolver/transclusion-content'`

## DTO Placement Decision
Two patterns exist in the codebase:
1. DTOs in `data/` directory with barrel exports (VaultThorgServerClient pattern).
2. DTOs inline in the interface file (MarkdownEditorThorgServerClient pattern for WikiLinkAutoComplete types).

I chose option 1 (`data/wikiLinkResolver/`) because:
- The DTOs serve both the grouping client AND the resolver, so they should be independently importable.
- The `data/` directory already has subdirectories for grouped types (`graph/`, `health/`).
- Keeps the interface file clean and focused on the contract.

## Important Pattern Details Confirmed
- L1Impl imports impl classes directly (not via barrel) -- e.g., `import { VaultThorgServerClientImpl } from './VaultThorgServerClientImpl'`
- Grouping client impls import their interface from `'../XXXThorgServerClient'` (parent directory)
- Grouping client impls import L0 from `'./ThorgServerClientImpl'` (same directory)
- Tests use `vi.fn()` mocking pattern with `as unknown as ThorgServerClientL0` cast
- One assert per `it` block is preferred but existing VaultThorgServerClientImpl.test.ts sometimes has 2 (expect call + expect result) in one block -- this is acceptable for pass-through tests where the two assertions are tightly coupled.

## Plan Quality Notes
- Plan is comprehensive but not over-specified.
- Code snippets are minimal (only the mapping pseudocode in Phase E which is the non-obvious logic).
- All file paths verified to exist or confirmed as new files.
- No open questions remain.
