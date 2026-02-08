# Phase 03: Client Integration

## Objective
Implement the TypeScript client that calls the wiki link resolver server endpoints: a grouping HTTP client (`WikiLinkResolverThorgServerClient`), a `WikiLinkResolver` implementation (`ThorgServerWikiLinkResolver`), TypeScript-side DTOs, and tests.

## Prerequisites
- Phase 01 (Foundation) must be complete — `NotePath` type and updated `WikiLinkMetadata`
- Phase 02 (Server) must be complete — server endpoints are available

## Scope
### In Scope
- `WikiLinkResolverThorgServerClient` interface + impl (grouping HTTP client with hardcoded URLs)
- `ThorgServerWikiLinkResolver` class implementing `WikiLinkResolver` using the grouping client
- TypeScript request/response DTOs mirroring server-side DTOs
- Register grouping client in `ThorgServerClient` interface and `ThorgServerClientL1Impl`
- Tests for `ThorgServerWikiLinkResolver`

### Out of Scope
- Wiring `ThorgServerWikiLinkResolver` into the editor (that's a separate feature — editor currently receives resolver via props)
- UI changes

## Implementation Guidance

### Grouping HTTP Client
- **Interface file:** `thorg-core-shared-ts/src/core/thorgClient/WikiLinkResolverThorgServerClient.ts`
- **Impl file:** `thorg-core-shared-ts/src/core/thorgClient/impl/WikiLinkResolverThorgServerClientImpl.ts`
- **Pattern:** Follow `VaultThorgServerClient` / `VaultThorgServerClientImpl`
  - Interface defines 2 methods (one for metadata, one for transclusion)
  - Impl takes `ThorgServerClientL0` and calls `postCallWithRequest<T>` with hardcoded URL paths
  - URL paths must match `ThorgServerConstants` values from Phase 02

### WikiLinkResolver Implementation
- **File:** `thorg-core-shared-ts/src/core/thorgClient/ThorgServerWikiLinkResolver.ts`
- Implements `WikiLinkResolver` from `@thorg/core-data-only`
- Constructor takes `WikiLinkResolverThorgServerClient`
- `getMetadataForWikiLink(target)`:
  - Calls grouping client with `{ target: target.target, alias: target.alias, selectedNoteId: target.selectedNoteId }`
  - Maps response items to `WikiLinkMetadata` (including `path` as `NotePath`)
- `getTransclusionContent(target)`:
  - Calls grouping client
  - Maps response items to `TransclusionNote` objects

### TypeScript DTOs
- Define request/response types that mirror the Kotlin DTOs from Phase 02
- Place near the client code (e.g., in `thorgClient/data/` or alongside the client files)
- These are simple interfaces — no special serialization needed (JSON works natively in TS)

### Registration in ThorgServerClient
- **Interface:** Add `readonly wikiLinkResolverClient: WikiLinkResolverThorgServerClient` to `ThorgServerClient`
- **Impl:** Instantiate `WikiLinkResolverThorgServerClientImpl` in `ThorgServerClientL1Impl` constructor, passing `l0Client`

### Tests
- Test `ThorgServerWikiLinkResolver` with a mock `WikiLinkResolverThorgServerClient`
- Cover: single result, multiple results, empty results, selectedNoteId passthrough
- Verify `NotePath` branding is preserved in returned metadata

## Acceptance Criteria
- [ ] `WikiLinkResolverThorgServerClient` interface and impl exist
- [ ] `ThorgServerWikiLinkResolver` implements `WikiLinkResolver` correctly
- [ ] TS DTOs mirror server-side DTOs
- [ ] Grouping client registered in `ThorgServerClient` / `ThorgServerClientL1Impl`
- [ ] URL paths match `ThorgServerConstants` values
- [ ] Unit tests cover all resolution scenarios (single, multi, empty, selectedNoteId)
- [ ] `NotePath` type is correctly applied to returned metadata
- [ ] All existing tests pass

## Notes
- `ThorgServerWikiLinkResolver` is the class that external code (e.g., editor setup) will use. It's the production replacement for `DevWikiResolver`.
- The grouping client (`WikiLinkResolverThorgServerClient`) handles HTTP concerns. `ThorgServerWikiLinkResolver` handles mapping to `WikiLinkResolver` contract. This separation follows SRP.
- Wiring `ThorgServerWikiLinkResolver` into the actual editor props is NOT part of this phase — the editor already accepts any `WikiLinkResolver` via its props.
