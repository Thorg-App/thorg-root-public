# Phase 02: Server

## Objective
Implement the Kotlin server-side wiki link resolution: a `WikiLinkResolverModel` with business logic, a thin `WikiLinkResolverController`, API DTOs, URL constants, and wiring into the kernel.

## Prerequisites
- Phase 01 (Foundation) must be complete — `WikiLinkMetadata` now includes `path`

## Scope
### In Scope
- `WikiLinkResolverModel` interface + `WikiLinkResolverModelImpl` (same file) in `kernel/itnernalApi/vsc/`
- `WikiLinkResolverController` in `controller/vsc/`
- `WikiLinkResolverOperations` interface for the controller
- API request/response DTOs (JVM-only, NOT in shared KMP module)
- URL path constants in `ThorgServerConstants`
- Wire model into `VSCInternalAPI` → `VSCInternalAPIImpl` → `ThorgKernelBuilder`
- Tests for model and controller

### Out of Scope
- TypeScript client implementation (Phase 03)
- Shared KMP DTOs (explicitly avoided due to JSON List serialization issues)

## Implementation Guidance

### Model Layer
- **File:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkResolverModel.kt`
  - Contains both the interface and the `Impl` class
- **Dependencies:** `NoteNameIndex` (or `VaultAwareNoteNameIndex`) for name-based lookup
- **Method: getMetadataForWikiLink**
  - Takes target string + optional selectedNoteId
  - Calls `noteNameIndex.notesForName(target.lowercase())`
  - If `selectedNoteId` is provided, filter to matching note
  - Maps each `Note` → metadata: `title`, `id` (from `note.id`), `vaultName` (from `note.vault.name`), `path` (from `note.fullFilePathStr`)
- **Method: getTransclusionContent**
  - Same lookup as above
  - Additionally includes `note.markdownContentRaw()` and `note.vault.name` for content

### Controller Layer
- **File:** `thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/WikiLinkResolverController.kt`
- **Pattern:** Follow `MarkdownEditorAutoCompleteController` — thin wrapper calling `thorgKernel.api.vsc.wikiLinkResolver.*`
- 2 POST endpoints
- Uses `withRequestContext(out)` wrapper

### Operations Interface
- Define alongside or near the controller
- Annotated with Micronaut `@Post` for each endpoint

### API DTOs (JVM-only)
- **Request:** `WikiLinkResolverApiRequest` with `target: String`, `alias: String?`, `selectedNoteId: String?`
- **Metadata Response:** Contains list of items, each with `title`, `id`, `vaultName`, `path` (all Strings)
- **Transclusion Response:** Contains list of items, each with metadata fields + `rawMarkdownWithoutFrontmatter`, `vaultName`
- Place in `thorgServer` or `thorgServerInterface` package (NOT `thorgCoreShared`)
- Annotate with `@Serdeable` for Micronaut JSON serialization

### URL Constants
- **File:** `ThorgServerConstants.kt`
- Add nested classes under an appropriate parent (e.g., `VSC.PerView` or new `WikiLinkResolver` section)
- Example: `/vsc/wiki-link-resolver/metadata`, `/vsc/wiki-link-resolver/transclusion-content`

### Wiring
- Add `val wikiLinkResolver: WikiLinkResolverModel` to `VSCInternalAPI` interface
- Add `override val wikiLinkResolver` to `VSCInternalAPIImpl` constructor
- Create `WikiLinkResolverModelImpl` in `ThorgKernelBuilder` and pass to `VSCInternalAPIImpl`

## Acceptance Criteria
- [ ] `WikiLinkResolverModel` interface has 2 methods matching `WikiLinkResolver` contract
- [ ] `WikiLinkResolverModelImpl` uses `NoteNameIndex` to resolve notes by target name
- [ ] `selectedNoteId` filtering works when provided
- [ ] Empty list returned when no notes match
- [ ] Controller is thin (no business logic, just routes to model)
- [ ] URL constants defined in `ThorgServerConstants`
- [ ] Model is wired into `VSCInternalAPI` and accessible via `thorgKernel.api.vsc.wikiLinkResolver`
- [ ] Unit tests for `WikiLinkResolverModelImpl` (single-vault, multi-vault, not found, selectedNoteId)
- [ ] Integration/controller tests for both endpoints
- [ ] All existing tests pass

## Notes
- DTOs are JVM-only. TypeScript will define its own mirror types in Phase 03.
- `alias` is passed through in the request but does NOT affect note lookup (same as `DevWikiResolver` behavior).
- The model should handle stub notes appropriately — `note.markdownContentRaw()` returns empty string for stubs.
