# DRY Review: Phase 03 Client Integration

## Status: COMPLETE -- 1 fix applied

## Violation Found and Fixed

### Duplicated metadata mapping in `ThorgServerWikiLinkResolver.ts`

**File:** `source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/ThorgServerWikiLinkResolver.ts`

**What was duplicated:** The knowledge of "how to map a resolved note API item to `WikiLinkMetadata` with `NotePath` branding" appeared in two places:

1. `getMetadataForWikiLink` -- inline mapping of `{title, id, vaultName, path as NotePath}`
2. `getTransclusionContent` -- identical mapping nested inside the `metadata` property of `TransclusionNote`

**Why this is knowledge duplication:** If `WikiLinkMetadata` gains a new field, or `NotePath` branding logic changes, or server response field names change, BOTH locations would need to change together. Same knowledge, expressed twice.

**Fix:** Extracted `private static toMetadata(item: WikiLinkResolvedNoteApiItem): WikiLinkMetadata` method. This works for both call sites because TypeScript structural typing allows `WikiLinkResolvedTransclusionApiItem` (which has the 4 base fields plus `rawMarkdownWithoutFrontmatter`) to be passed where `WikiLinkResolvedNoteApiItem` is expected.

## Items Analyzed But NOT Violations

| Area | Why NOT a violation |
|------|---------------------|
| `WikiLinkResolvedNoteApiItem` vs `WikiLinkResolvedTransclusionApiItem` field overlap in DTOs | These are wire-format DTOs mirroring the Kotlin server's intentionally flat structure. Extracting common fields would create a TS abstraction that does not exist on the server wire format. |
| Hardcoded URL paths in `WikiLinkResolverThorgServerClientImpl` | Different endpoints = different knowledge. Consistent with existing `VaultThorgServerClientImpl` pattern. |
| Similar test data across `WikiLinkResolverThorgServerClientImpl.test.ts` and `ThorgServerWikiLinkResolver.test.ts` | These test files test different concerns (URL passthrough vs domain mapping). The data happens to look similar but would change independently. |
| Structural similarity between `WikiLinkResolverThorgServerClientImpl` and `VaultThorgServerClientImpl` | Same architectural pattern but different domain operations. Incidental structural similarity, not knowledge duplication. |

## Test Results

All 10 wiki-link-resolver tests pass. All 417 core-shared tests pass (35 test files).
