# Wiki Link Resolver

## Problem Statement
There is no production implementation of `WikiLinkResolver` that calls the actual thorg server. Currently only dev/test implementations exist (`DevWikiResolver`, `NO_OP_WIKI_LINK_RESOLVER`). We need an end-to-end server-backed resolution path so the WYSIWYG editor can resolve wiki links against real note data: **TS client → HTTP → Kotlin controller → model → NoteNameIndex**.

## Goals
- Expose wiki link resolution as a server API (2 endpoints mirroring `WikiLinkResolver` methods)
- Implement `ThorgServerWikiLinkResolver` in TypeScript that calls the server
- Add `NotePath` branded type to `WikiLinkMetadata` for note path representation
- Move `Brand.ts` to `thorg-core-data-only-ts` so branded types can be used in data-only packages

## Non-Goals (Out of Scope)
- UI changes to consume the new `path` field
- Changing how wiki links are rendered in the editor
- Auto-generating DTOs across Kotlin/TypeScript (manual mirroring)
- Shared KMP DTOs (due to JSON List serialization issues — DTOs are duplicated per side)

## Solution Overview
Create a `WikiLinkResolverModel` on the Kotlin side that uses `NoteNameIndex` to look up notes by target name. Expose it via a thin `WikiLinkResolverController`. On the TypeScript side, create a grouping HTTP client (`WikiLinkResolverThorgServerClient`) and a `ThorgServerWikiLinkResolver` that implements the `WikiLinkResolver` interface using that client. Extend `WikiLinkMetadata` with a `NotePath` branded type.

## User-Facing Behavior

- **Behavior: Single-vault metadata resolution**
  - GIVEN the thorg server has notes indexed
  - WHEN `getMetadataForWikiLink` is called with a target matching one note
  - THEN it returns a single-element array with title, id, vaultName, and path (absolute file path)

- **Behavior: Multi-vault metadata resolution**
  - GIVEN the thorg server has notes in multiple vaults with the same name
  - WHEN `getMetadataForWikiLink` is called with that target
  - THEN it returns an array with one entry per matching note across vaults

- **Behavior: Metadata with selectedNoteId disambiguation**
  - GIVEN the thorg server has multiple notes matching a target
  - WHEN `getMetadataForWikiLink` is called with `selectedNoteId` set
  - THEN it returns only the note matching that ID

- **Behavior: Metadata not found**
  - GIVEN no notes match the target
  - WHEN `getMetadataForWikiLink` is called
  - THEN it returns an empty array

- **Behavior: Transclusion content resolution**
  - GIVEN the thorg server has notes indexed
  - WHEN `getTransclusionContent` is called with a target
  - THEN it returns metadata + raw markdown content (without frontmatter) for each matching note

- **Behavior: Transclusion not found**
  - GIVEN no notes match the target
  - WHEN `getTransclusionContent` is called
  - THEN it returns an empty array

- **Error: Server unreachable**
  - GIVEN the thorg server is not running
  - WHEN any resolver method is called
  - THEN the promise rejects (existing editor error handling displays error state)

## Key Decisions
| Decision | Choice | Rationale |
|----------|--------|-----------|
| DTO placement | Non-shared (JVM-only Kotlin, TS-only TypeScript) | JSON List serialization issues with shared KMP DTOs (becomes KtList) |
| Model file organization | Interface in `kernel/itnernalApi/vsc/`, impl in `kernel/impl/internalApi/vsc/` (separate files) | Follows established codebase convention; interface file contains only domain types + interface |
| Note path representation | `NotePath` branded type in `thorg-core-data-only-ts` | Type safety; abstracts over file path (disk) vs URL path (web) |
| `Brand.ts` location | Move to `thorg-core-data-only-ts` | Needed by `NotePath` in data-only package; re-export from `@thorg/core-shared` for backward compat |
| Server lookup mechanism | `NoteNameIndex.notesForName()` | Existing index that resolves note names to Note objects across vaults |
| HTTP client pattern | Grouping client (`WikiLinkResolverThorgServerClient`) + resolver wrapper | Follows existing pattern (e.g., `VaultThorgServerClient`, `MarkdownEditorThorgServerClient`) |
| `selectedNoteId` handling | Filter results on server when provided | Reduces client-side logic; server has authoritative note data |

## Key Types & Interfaces

| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `NotePath` | Branded type for note path (file path or URL) | `thorg-core-data-only-ts` | `Branded<string, 'NotePath'>` |
| `WikiLinkResolverModel` | Server-side business logic for resolution | `kernel/itnernalApi/vsc/` | `getMetadata(...)`, `getTransclusionContent(...)` |
| `WikiLinkResolverController` | Thin HTTP wrapper | `controller/vsc/` | 2 POST endpoints |
| `WikiLinkResolverThorgServerClient` | TS grouping client for HTTP calls | `thorg-core-shared-ts/thorgClient/` | mirrors server endpoints |
| `ThorgServerWikiLinkResolver` | Production `WikiLinkResolver` impl | `thorg-core-shared-ts` | implements `WikiLinkResolver` via HTTP client |

## Components / Architecture

```
WYSIWYG Editor
    ↓ calls WikiLinkResolver interface
ThorgServerWikiLinkResolver (implements WikiLinkResolver)
    ↓ delegates to
WikiLinkResolverThorgServerClient (grouping HTTP client)
    ↓ HTTP POST via ThorgServerClientL0
WikiLinkResolverController (thin Micronaut controller)
    ↓ routes to thorgKernel.api.vsc.wikiLinkResolver
WikiLinkResolverModel (business logic)
    ↓ uses
NoteNameIndex.notesForName() → Note objects
    ↓ maps to
metadata (title, id, vaultName, path) + content (markdownContentRaw)
```

## Approved Behavior Changes

| Existing Behavior | Approved Change | Approval Note |
|-------------------|-----------------|---------------|
| `WikiLinkMetadata` has 3 fields (title, id, vaultName) | Adding required `path: NotePath` field | Explicitly approved |
| `DevWikiResolver` returns metadata without path | Updated to include `path` in test data | Explicitly approved |
| `Brand.ts` lives in `thorg-core-shared-ts` | Moved to `thorg-core-data-only-ts` (re-exported for backward compat) | Explicitly approved |

## Success Criteria
- [x] `Brand.ts` lives in `thorg-core-data-only-ts` and existing imports via `@thorg/core-shared` still work
- [x] `NotePath` branded type exists with documentation explaining file path vs URL semantics
- [x] `WikiLinkMetadata.path` is typed as `NotePath`
- [x] `DevWikiResolver` and test fixtures updated for `path` field
- [x] Server endpoints resolve wiki links via `NoteNameIndex` and return metadata + content
- [x] `WikiLinkResolverModel` contains all business logic; controller is a thin wrapper
- [x] `ThorgServerWikiLinkResolver` correctly calls server and returns typed results
- [x] All new code has tests (Phase 02: 20 model + 7 controller; Phase 03: 8 resolver + 2 client impl)
- [x] Existing tests pass (updated for `path` field)
- [x] Auto-load CLAUDE.md updated with model layer guidance
- [x] **INVARIANT**: Existing user-facing behaviors NOT listed in "Approved Behavior Changes" SHALL remain unchanged
- [x] **INVARIANT**: Tests that solidify existing user behavior SHALL NOT be deleted or modified without explicit approval

## Phases Overview
| Phase | Name | Summary |
|-------|------|---------|
| 01 | Foundation | Move `Brand.ts`, add `NotePath` type, add `path` to `WikiLinkMetadata`, update `DevWikiResolver`/tests, update CLAUDE.md auto_load |
| 02 | Server | Kotlin `WikiLinkResolverModel` + `WikiLinkResolverController` + DTOs + wiring + URL constants + tests |
| 03 | Client Integration | TS `WikiLinkResolverThorgServerClient` + `ThorgServerWikiLinkResolver` + TS DTOs + tests |

See individual task files in `./tasks/done/` for details. All phases complete.

## Callouts

| What | Why It's Called Out | Why It Was Done |
|------|-------------------|-----------------|
| `kernel/itnernalApi/` directory has a typo in the name | The auto_load guidance initially used the "corrected" spelling `kernel/internalApi/` which would mislead anyone looking for the actual directory | DOC_FIXER corrected to match the real directory name `kernel/itnernalApi/` — the pre-existing typo is the actual package path |
| `DevWikiResolver.ts` was split into `DevNotes.ts` + `DevWikiResolver.ts` | SRP_FIXER identified that data layer (13 dev notes, 106-line HTML content) and resolver logic were mixed | The data layer had its own independent consumer (`DevBootstrapApp.tsx`), confirming it is a distinct cohesive unit worth separating |
| No callouts during 01_foundation.md implementation itself | All sub-steps A-F implemented exactly per plan with no deviations | The task was well-specified and straightforward |
| Domain types + API DTOs kept separate (Option B) | Model uses `WikiLinkResolvedNote`/`WikiLinkResolvedTransclusion` domain types; controller maps to `*ApiItem` DTOs. No shared KMP DTOs. | Domain and wire contracts change independently (API versioning, API-only fields) |
| `WikiLinkResolverOperations` interface dropped | VSC controllers do not use Operations interfaces (confirmed by examining existing `MarkdownEditorAutoCompleteController`) | Follows established pattern -- adding one would be inconsistent |
| `WikiLinkResolvedTransclusion` composes `WikiLinkResolvedNote` | SRP fix: metadata fields (title, id, vaultName, path) were duplicated across both domain types | Eliminates shotgun surgery when adding metadata fields; single `Note.toResolvedNote()` mapping |
| `FakeNoteNameIndex` extracted to `thorgCoreTestTools` | DRY fix: 3 test files had private copies of the same ~30-line NoteNameIndex fake | Shared fake with lambda-based `notesForName` lookup; existing test helpers remain local |
| DTO annotations simplified | Request: `@Serdeable @Introspected`; Response: `@Serdeable` only (no `@Serializable`, no `AsgardSerializable`) | JVM-only DTOs consumed only by Micronaut; `@SerdeImport` unnecessary since DTOs are in `thorgServer` compile unit |
| No callouts during 03_client_integration | All sub-phases A-G implemented per plan with no deviations | Task was well-specified; followed existing grouping client patterns exactly |

## Open Questions (if any)
- None — all requirements clarified during spec creation.
