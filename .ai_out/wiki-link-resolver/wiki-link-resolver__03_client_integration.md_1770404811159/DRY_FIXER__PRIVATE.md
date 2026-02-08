# DRY_FIXER Private Context

## Analysis Approach

Reviewed all 6 new files in Phase 03 plus compared against existing analogous patterns (VaultThorgServerClient, VaultThorgServerClientImpl) and Kotlin server DTOs.

Applied the core DRY question: "If requirements change, will this code change together or separately?"

## Change Made

**File:** `ThorgServerWikiLinkResolver.ts`

Extracted `private static toMetadata(item: WikiLinkResolvedNoteApiItem): WikiLinkMetadata` to deduplicate the API-item-to-domain-metadata mapping that was inline in both `getMetadataForWikiLink` and `getTransclusionContent`.

Key insight: TypeScript structural typing makes `WikiLinkResolvedTransclusionApiItem` assignable to `WikiLinkResolvedNoteApiItem` since it has all 4 required fields (title, id, vaultName, path) plus additional ones. No type widening needed.

## Items Deliberately Left Alone

1. **Wire-format DTO field overlap** -- `WikiLinkResolvedNoteApiItem` and `WikiLinkResolvedTransclusionApiItem` share 4 fields but are separate wire-format types. The Kotlin server has them as separate `@Serdeable` data classes. Extracting a common base in TS would create a client-side abstraction diverging from the server's flat wire format. If the server changes one independently, the TS side should follow suit independently.

2. **Test data** -- The test data in `WikiLinkResolverThorgServerClientImpl.test.ts` and `ThorgServerWikiLinkResolver.test.ts` looks similar but tests fundamentally different concerns. Extracting shared fixtures would couple tests that should remain independent.

3. **Client impl structural pattern** -- `WikiLinkResolverThorgServerClientImpl` follows the same pattern as `VaultThorgServerClientImpl`. This is architectural consistency, not knowledge duplication. Each impl maps to different server endpoints with different semantics.

## Test Verification

- Wiki-link-resolver tests: 10/10 pass
- Core-shared library: 417/417 pass (35 test files)
- Broader test suite has pre-existing environment-related failures (69 test files) unrelated to this change
