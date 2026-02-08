# Phase 03: Client Integration -- Implementation Plan

## 1. Problem Understanding

### Goal
Implement the TypeScript client-side integration for the wiki link resolver feature. This consists of:
1. A **grouping HTTP client** (`WikiLinkResolverThorgServerClient`) that calls the two server endpoints.
2. A **`WikiLinkResolver` implementation** (`ThorgServerWikiLinkResolver`) that maps between the HTTP DTOs and the domain types (`WikiLinkMetadata`, `TransclusionNote`).
3. **TypeScript DTOs** mirroring the Kotlin server DTOs.
4. **Registration** in `ThorgServerClient` / `ThorgServerClientL1Impl`.
5. **Tests** for `ThorgServerWikiLinkResolver` (mapping logic).

### Constraints
- Follow established patterns exactly (VaultThorgServerClient, MarkdownEditorThorgServerClient).
- TS DTOs are simple interfaces (JSON works natively).
- URL paths are hardcoded strings without leading slash (matching existing convention).
- `NotePath` branding must be applied via `as NotePath` cast when mapping API response strings.
- `ThorgServerWikiLinkResolver` tests mock the grouping client, NOT the L0 client.
- Grouping client impl tests mock the L0 client (following VaultThorgServerClientImpl.test.ts pattern).

### Assumptions
- Phase 01 (Foundation) and Phase 02 (Server) are complete.
- `WikiLinkResolver`, `WikiLinkTarget`, `WikiLinkMetadata`, `TransclusionNote`, `NoteContent`, `NotePath` all exist in `@thorg/core-data-only`.
- Server endpoints are operational at the paths defined in `ThorgServerConstants.kt`.

---

## 2. High-Level Architecture

```
WikiLinkResolver (interface, @thorg/core-data-only)
       ^
       | implements
       |
ThorgServerWikiLinkResolver (class, thorg-core-shared-ts/thorgClient/)
       |
       | delegates to
       v
WikiLinkResolverThorgServerClient (interface, thorg-core-shared-ts/thorgClient/)
       ^
       | implements
       |
WikiLinkResolverThorgServerClientImpl (class, thorg-core-shared-ts/thorgClient/impl/)
       |
       | uses
       v
ThorgServerClientL0.postCallWithRequest<T>(url, request)
```

**Data flow for `getMetadataForWikiLink(target)`:**
1. `ThorgServerWikiLinkResolver` receives `WikiLinkTarget`.
2. Constructs `WikiLinkResolverApiRequest` from `WikiLinkTarget` fields.
3. Calls `WikiLinkResolverThorgServerClient.getMetadata(request)`.
4. Receives `WikiLinkResolverMetadataApiResponse` (JSON auto-deserialized).
5. Maps each `WikiLinkResolvedNoteApiItem` to `WikiLinkMetadata` (branding `path` as `NotePath`).
6. Returns `readonly WikiLinkMetadata[]`.

**Data flow for `getTransclusionContent(target)` is analogous**, mapping to `TransclusionNote[]`.

---

## 3. Implementation Phases

### Phase A: TypeScript DTOs

**Goal:** Define TypeScript interfaces that mirror the Kotlin server request/response DTOs.

**File:** `thorg-core-shared-ts/src/core/thorgClient/data/wikiLinkResolver/WikiLinkResolverApiTypes.ts`

**Rationale for placement:** The existing `data/` directory holds all API request/response types. A subdirectory `wikiLinkResolver/` groups the three related interfaces together cleanly, following the pattern of `data/graph/` and `data/health/`.

**Types to define:**

| Interface | Fields | Mirrors (Kotlin) |
|-----------|--------|-------------------|
| `WikiLinkResolverApiRequest` | `target: string`, `alias?: string \| null`, `selectedNoteId?: string \| null` | `WikiLinkResolverApiRequest.kt` |
| `WikiLinkResolverMetadataApiResponse` | `items: WikiLinkResolvedNoteApiItem[]` | `WikiLinkResolverMetadataApiResponse.kt` |
| `WikiLinkResolvedNoteApiItem` | `title: string`, `id: string`, `vaultName: string`, `path: string` | embedded in same file |
| `WikiLinkResolverTransclusionApiResponse` | `items: WikiLinkResolvedTransclusionApiItem[]` | `WikiLinkResolverTransclusionApiResponse.kt` |
| `WikiLinkResolvedTransclusionApiItem` | `title: string`, `id: string`, `vaultName: string`, `path: string`, `rawMarkdownWithoutFrontmatter: string` | embedded in same file |

**Barrel export:** Create `data/wikiLinkResolver/index.ts` exporting all types. Add `export * from './wikiLinkResolver'` to `data/index.ts`.

**Key details:**
- `path` in the API items is `string` (not `NotePath`). Branding happens in the mapping layer (`ThorgServerWikiLinkResolver`), not in the DTO.
- `alias` and `selectedNoteId` are optional properties with `string | null` to match nullable Kotlin fields. The `?` makes them optional in TS, and `| null` allows explicit null values (matching JSON `null`).

### Phase B: Grouping HTTP Client Interface

**Goal:** Define the `WikiLinkResolverThorgServerClient` interface.

**File:** `thorg-core-shared-ts/src/core/thorgClient/WikiLinkResolverThorgServerClient.ts`

**Pattern reference:** `VaultThorgServerClient.ts`, `MarkdownEditorThorgServerClient.ts`

**Interface contract:**
- Two methods:
  1. `getMetadata(request: WikiLinkResolverApiRequest): Promise<WikiLinkResolverMetadataApiResponse>`
  2. `getTransclusionContent(request: WikiLinkResolverApiRequest): Promise<WikiLinkResolverTransclusionApiResponse>`
- JSDoc with `@link ThorgServerClient.wikiLinkResolverClient`
- Import DTOs from `'./data'`

**Barrel export:** Add `export { WikiLinkResolverThorgServerClient } from './WikiLinkResolverThorgServerClient'` to `thorgClient/index.ts`.

### Phase C: Grouping HTTP Client Implementation

**Goal:** Implement the grouping client that delegates to L0.

**File:** `thorg-core-shared-ts/src/core/thorgClient/impl/WikiLinkResolverThorgServerClientImpl.ts`

**Pattern reference:** `VaultThorgServerClientImpl.ts`, `MarkdownEditorThorgServerClientImpl.ts`

**Implementation details:**
- Constructor takes `ThorgServerClientL0`.
- `getMetadata` calls `l0Client.postCallWithRequest<WikiLinkResolverMetadataApiResponse>('vsc/api/per-view/wiki-link-resolver/metadata', request)`.
- `getTransclusionContent` calls `l0Client.postCallWithRequest<WikiLinkResolverTransclusionApiResponse>('vsc/api/per-view/wiki-link-resolver/transclusion-content', request)`.
- Both are one-liner async methods (matching established pattern).

**URL paths (no leading slash):**
- `'vsc/api/per-view/wiki-link-resolver/metadata'`
- `'vsc/api/per-view/wiki-link-resolver/transclusion-content'`

**Barrel export:** Add `export { WikiLinkResolverThorgServerClientImpl } from './WikiLinkResolverThorgServerClientImpl'` to `thorgClient/impl/index.ts`.

### Phase D: Registration in ThorgServerClient

**Goal:** Wire the new grouping client into the client hierarchy.

**Changes to `ThorgServerClient.ts` (interface):**
- Add import for `WikiLinkResolverThorgServerClient`.
- Add property: `readonly wikiLinkResolverClient: WikiLinkResolverThorgServerClient;`
- JSDoc: `/** Wiki link resolution operations. */`

**Changes to `ThorgServerClientImpl.ts` (ThorgServerClientL1Impl):**
- Add import for `WikiLinkResolverThorgServerClient` (from `'../WikiLinkResolverThorgServerClient'`).
- Add import for `WikiLinkResolverThorgServerClientImpl` (from `'./WikiLinkResolverThorgServerClientImpl'`).
- Add field: `public readonly wikiLinkResolverClient: WikiLinkResolverThorgServerClient;`
- In constructor: `this.wikiLinkResolverClient = new WikiLinkResolverThorgServerClientImpl(l0Client);`

### Phase E: ThorgServerWikiLinkResolver

**Goal:** Implement the `WikiLinkResolver` interface backed by the grouping HTTP client.

**File:** `thorg-core-shared-ts/src/core/thorgClient/ThorgServerWikiLinkResolver.ts`

**Rationale for placement:** This file lives alongside the other grouping client interfaces in `thorgClient/` because it IS a thorg server client concern -- it adapts the HTTP client to the domain interface. This matches the pattern where domain-specific implementations that depend on the thorg server client are colocated with the client code.

**Implementation details:**

- `implements WikiLinkResolver`
- Constructor takes `WikiLinkResolverThorgServerClient` (the grouping client interface, NOT the impl).
- `getMetadataForWikiLink(wikiLinkTarget: WikiLinkTarget)`:
  1. Build request: `{ target: wikiLinkTarget.target, alias: wikiLinkTarget.alias, selectedNoteId: wikiLinkTarget.selectedNoteId }`
  2. Call `this.client.getMetadata(request)`
  3. Map each item: `{ title: item.title, id: item.id, vaultName: item.vaultName, path: item.path as NotePath }`
  4. Return mapped array.
- `getTransclusionContent(wikiLinkTarget: WikiLinkTarget)`:
  1. Build request (same as above).
  2. Call `this.client.getTransclusionContent(request)`
  3. Map each item to `TransclusionNote`:
     ```
     {
       metadata: { title: item.title, id: item.id, vaultName: item.vaultName, path: item.path as NotePath },
       content: { rawMarkdownWithoutFrontmatter: item.rawMarkdownWithoutFrontmatter, vaultName: item.vaultName }
     }
     ```
  4. Return mapped array.

**Important:** The `as NotePath` cast is how branded types are applied at the boundary. The server returns a plain `string` for `path`, and we brand it here.

**Barrel export:** Add `export { ThorgServerWikiLinkResolver } from './ThorgServerWikiLinkResolver'` to `thorgClient/index.ts`.

### Phase F: Tests for WikiLinkResolverThorgServerClientImpl

**Goal:** Unit test the grouping client impl to verify correct URL paths and request forwarding.

**File:** `thorg-core-shared-ts/src/core/thorgClient/impl/WikiLinkResolverThorgServerClientImpl.test.ts`

**Pattern reference:** `VaultThorgServerClientImpl.test.ts`

**Test structure:**
- `describe('WikiLinkResolverThorgServerClientImpl')`
- `beforeEach`: Create mock L0 client with `vi.fn()` for `postCallWithRequest` and `getCallWithRequest`. Instantiate `WikiLinkResolverThorgServerClientImpl`.
- Tests:
  1. `describe('getMetadata')`
     - `it('GIVEN a valid request WHEN getMetadata is called THEN should POST to wiki-link-resolver/metadata')` -- Verify correct URL and request passthrough.
  2. `describe('getTransclusionContent')`
     - `it('GIVEN a valid request WHEN getTransclusionContent is called THEN should POST to wiki-link-resolver/transclusion-content')` -- Verify correct URL and request passthrough.

### Phase G: Tests for ThorgServerWikiLinkResolver

**Goal:** Unit test the mapping logic between API DTOs and domain types.

**File:** `thorg-core-shared-ts/src/core/thorgClient/ThorgServerWikiLinkResolver.test.ts`

**Mock target:** `WikiLinkResolverThorgServerClient` (interface), NOT L0 client. This isolates the mapping logic.

**Test structure:**

`describe('ThorgServerWikiLinkResolver')`

**Common test setup (beforeEach):**
- Create mock `WikiLinkResolverThorgServerClient` with `vi.fn()` for `getMetadata` and `getTransclusionContent`.
- Instantiate `ThorgServerWikiLinkResolver` with the mock.

**Test cases for `getMetadataForWikiLink`:**

1. **Single result:**
   - GIVEN server returns one item
   - WHEN `getMetadataForWikiLink({ target: 'my-note' })` is called
   - THEN returns array with one `WikiLinkMetadata` with correctly mapped fields
   - AND `path` is branded as `NotePath`

2. **Multiple results:**
   - GIVEN server returns two items (multi-vault)
   - WHEN called
   - THEN returns array with two `WikiLinkMetadata` items

3. **Empty results:**
   - GIVEN server returns empty items array
   - WHEN called
   - THEN returns empty array

4. **Request passes selectedNoteId:**
   - GIVEN a `WikiLinkTarget` with `selectedNoteId` set
   - WHEN called
   - THEN the request passed to the client includes `selectedNoteId`

5. **Request passes alias:**
   - GIVEN a `WikiLinkTarget` with `alias` set
   - WHEN called
   - THEN the request passed to the client includes `alias`

**Test cases for `getTransclusionContent`:**

6. **Single result:**
   - GIVEN server returns one transclusion item
   - WHEN `getTransclusionContent({ target: 'my-note' })` is called
   - THEN returns array with one `TransclusionNote` with correctly mapped `metadata` and `content`
   - AND `metadata.path` is branded as `NotePath`
   - AND `content.vaultName` matches `metadata.vaultName`
   - AND `content.rawMarkdownWithoutFrontmatter` is correctly mapped

7. **Multiple results:**
   - GIVEN server returns two transclusion items
   - WHEN called
   - THEN returns array with two `TransclusionNote` items

8. **Empty results:**
   - GIVEN server returns empty items array
   - WHEN called
   - THEN returns empty array

**NotePath branding verification:**
- In tests 1 and 6, verify that the returned `path` value equals the expected string value (proving it was correctly assigned). TypeScript branded types are compile-time only, so runtime equality confirms correct mapping. The important thing is that the type system enforces `NotePath` in the return type.

---

## 4. File Summary with Absolute Paths

All paths below are relative to:
`/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/thorgClient/`

| # | File | Action | Description |
|---|------|--------|-------------|
| 1 | `data/wikiLinkResolver/WikiLinkResolverApiTypes.ts` | **NEW** | TS DTOs mirroring Kotlin server DTOs |
| 2 | `data/wikiLinkResolver/index.ts` | **NEW** | Barrel export for wiki link resolver DTOs |
| 3 | `data/index.ts` | **MODIFY** | Add `export * from './wikiLinkResolver'` |
| 4 | `WikiLinkResolverThorgServerClient.ts` | **NEW** | Grouping client interface (2 methods) |
| 5 | `impl/WikiLinkResolverThorgServerClientImpl.ts` | **NEW** | Grouping client impl (delegates to L0) |
| 6 | `impl/WikiLinkResolverThorgServerClientImpl.test.ts` | **NEW** | Tests for grouping client impl |
| 7 | `ThorgServerClient.ts` | **MODIFY** | Add `wikiLinkResolverClient` property |
| 8 | `impl/ThorgServerClientImpl.ts` | **MODIFY** | Instantiate `WikiLinkResolverThorgServerClientImpl` in `ThorgServerClientL1Impl` constructor |
| 9 | `ThorgServerWikiLinkResolver.ts` | **NEW** | `WikiLinkResolver` implementation backed by grouping client |
| 10 | `ThorgServerWikiLinkResolver.test.ts` | **NEW** | Tests for mapping logic |
| 11 | `index.ts` | **MODIFY** | Export `WikiLinkResolverThorgServerClient` and `ThorgServerWikiLinkResolver` |
| 12 | `impl/index.ts` | **MODIFY** | Export `WikiLinkResolverThorgServerClientImpl` |

---

## 5. Technical Considerations

### NotePath Branding
The `as NotePath` cast is the standard pattern for branded types in this codebase (see `Brand.ts` documentation). The server returns `path` as a plain `string`; branding happens at the mapping boundary in `ThorgServerWikiLinkResolver`. This is the single point where the string-to-NotePath transition occurs.

### Optional Fields in Request DTO
`alias` and `selectedNoteId` are `string | null` with `?` optional marker. When a `WikiLinkTarget` does not have these set, they will be `undefined` in TS. JSON serialization of `undefined` properties omits them entirely, and the Kotlin `@Serdeable` deserialization uses the default `null` value. This is compatible.

### URL Path Convention
Existing impl files use URL paths WITHOUT a leading slash (e.g., `'vault/register'`, `'vsc/api/per-view/active-markdown-editor/change-from-native'`). The axios instance's `baseURL` configuration handles the joining. Our paths follow this convention.

### Error Handling
No special error handling is needed. The L0 client already throws on non-200 responses. `ThorgServerWikiLinkResolver` lets errors propagate -- the existing editor error handling displays error state when the promise rejects (documented in the high-level design as "Server unreachable" behavior).

---

## 6. Testing Strategy

### Unit Tests (Phase F + G)
- **WikiLinkResolverThorgServerClientImpl tests**: Verify correct URL paths and request passthrough (mock L0 client).
- **ThorgServerWikiLinkResolver tests**: Verify mapping logic (mock grouping client interface).

### Manual Verification
- After implementation, run `npm run test` from `source/app/thorg-vscode` to ensure all existing tests pass.
- Run `./compile.sh` from `source/app/thorg-vscode` to ensure compilation succeeds.

### What is NOT Tested Here
- HTTP serialization/deserialization (covered by Kotlin controller integration tests in Phase 02).
- End-to-end resolution (would require a running server; covered by separate integration test if desired).
- Wiring into the editor (out of scope per task spec).

---

## 7. Acceptance Criteria Alignment

| Acceptance Criterion | Covered By |
|---------------------|------------|
| `WikiLinkResolverThorgServerClient` interface and impl exist | Phase B + C |
| `ThorgServerWikiLinkResolver` implements `WikiLinkResolver` correctly | Phase E |
| TS DTOs mirror server-side DTOs | Phase A |
| Grouping client registered in `ThorgServerClient` / `ThorgServerClientL1Impl` | Phase D |
| URL paths match `ThorgServerConstants` values | Phase C (verified in Phase F tests) |
| Unit tests cover all resolution scenarios (single, multi, empty, selectedNoteId) | Phase G |
| `NotePath` type is correctly applied to returned metadata | Phase E (verified in Phase G tests) |
| All existing tests pass | Manual verification step |

---

## 8. Implementation Order

The phases should be executed in order A through G. Each phase builds on the previous:

1. **Phase A** (DTOs) -- no dependencies, provides types for everything else.
2. **Phase B** (Interface) -- depends on A (uses DTOs).
3. **Phase C** (Impl) -- depends on B (implements interface).
4. **Phase D** (Registration) -- depends on B and C (wires into client hierarchy).
5. **Phase E** (ThorgServerWikiLinkResolver) -- depends on B (uses grouping client interface).
6. **Phase F** (Impl tests) -- depends on C.
7. **Phase G** (Resolver tests) -- depends on E.

Phases F and G are independent of each other and can be done in either order.

**Commit strategy:** A single commit for the entire phase is appropriate given the scope is focused and coherent. Alternatively, commit after Phase D (all plumbing done) and again after Phase G (all tests done).

---

## 9. Open Questions / Decisions Needed

None. All requirements are clearly specified from Phase 01/02 context and the task spec.
