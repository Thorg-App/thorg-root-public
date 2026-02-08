# Phase 02: Server -- Implementation Plan

## Problem Understanding

Implement the Kotlin server-side wiki link resolution: a `WikiLinkResolverModel` with business logic that uses `NoteNameIndex` to resolve wiki links by target name, a thin `WikiLinkResolverController` exposing 2 POST endpoints, API DTOs, URL constants, and wiring into the kernel's `VSCInternalAPI`.

**Key constraint**: DTOs must be JVM-only (in `thorgServer`/`thorgServerInterface`), NOT in shared KMP module, due to JSON List serialization issues (becomes KtList).

## Key Architectural Decision: DTO Placement & Model Interface Types

### The Problem

The task spec says DTOs must be JVM-only in `thorgServer`. But the model interface lives in `thorgCore` (`kernel/itnernalApi/vsc/`), and `thorgCore` cannot depend on `thorgServer`. So the model interface CANNOT use `thorgServer` DTOs as parameter/return types.

### Decision: Option B -- Domain-level types in model, controller maps to API DTOs

- The model defines small domain-level result data classes (in the same `WikiLinkResolverModel.kt` file) that use plain Kotlin types.
- The controller maps between API DTOs (`@Serdeable` in `serverInterface`) and domain result types.
- This follows the existing pattern in `MarkdownEditorChangeController`, which calls model methods returning domain types and maps via extension functions like `result.toNativeEditorApiResponse()`.

### Why NOT the other options

- **Option A** (shared KMP DTOs): Explicitly rejected by task spec due to JSON List serialization issues.
- **Option C** (DTOs in thorgCore JVM source set): Adds Micronaut `@Serdeable`/`@Introspected` dependencies to thorgCore, which is wrong -- thorgCore must not include server dependencies.
- **Follow existing WikiLinkAutoCompleteModel pattern** (model uses shared DTOs directly): Would work if DTOs were in `thorgCoreShared`, but that is explicitly forbidden for this feature.

### Rationale

Option B is the cleanest separation. The model stays pure domain logic without any serialization concerns. The controller is a thin adapter mapping between HTTP DTOs and domain types. This follows SRP -- the model is about business logic, the controller is about HTTP transport.

---

## High-Level Architecture

```
WikiLinkResolverController (thorgServer)
  |-- receives: WikiLinkResolverApiRequest (@Serdeable, in serverInterface)
  |-- calls: thorgKernel.api.vsc.wikiLinkResolver.getMetadataForWikiLink(target, selectedNoteId)
  |-- returns domain: List<WikiLinkResolvedNote>
  |-- maps to: WikiLinkResolverMetadataApiResponse (@Serdeable, in serverInterface)
  |
  |-- calls: thorgKernel.api.vsc.wikiLinkResolver.getTransclusionContent(target, selectedNoteId)
  |-- returns domain: List<WikiLinkResolvedTransclusion>
  |-- maps to: WikiLinkResolverTransclusionApiResponse (@Serdeable, in serverInterface)

WikiLinkResolverModel (thorgCore, kernel/itnernalApi/vsc/)
  |-- uses: NoteNameIndex.notesForName(target.lowercase())
  |-- filters by selectedNoteId when provided
  |-- maps Note -> WikiLinkResolvedNote / WikiLinkResolvedTransclusion
```

---

## Implementation Phases

### Phase A: Domain Result Types + Model Interface & Impl

**Goal**: Create the model with domain-level types in `thorgCore`.

**File**: `source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkResolverModel.kt`

Contains (all in one file, following the KISS decision from the high-level design):

1. **`WikiLinkResolvedNote`** -- data class with: `title: String`, `id: String`, `vaultName: String`, `path: String`
2. **`WikiLinkResolvedTransclusion`** -- data class with: `title: String`, `id: String`, `vaultName: String`, `path: String`, `rawMarkdownWithoutFrontmatter: String`
3. **`WikiLinkResolverModel`** -- interface with:
   - `suspend fun getMetadataForWikiLink(target: String, selectedNoteId: String?): List<WikiLinkResolvedNote>`
   - `suspend fun getTransclusionContent(target: String, selectedNoteId: String?): List<WikiLinkResolvedTransclusion>`
4. **`WikiLinkResolverModelImpl`** -- class implementing the interface:
   - Constructor dependency: `noteNameIndex: NoteNameIndex`
   - Both methods share the same lookup-and-filter logic: call `noteNameIndex.notesForName(target.lowercase())`, optionally filter by `selectedNoteId`, then map `Note` to the appropriate domain result type.
   - Extract a private helper: `resolveNotes(target: String, selectedNoteId: String?): List<Note>` to DRY up the shared lookup + filter logic.
   - Mapping from `Note`:
     - `title` = `note.title`
     - `id` = `note.id`
     - `vaultName` = `note.vault.name`
     - `path` = `note.fullFilePathStr`
     - `rawMarkdownWithoutFrontmatter` = `note.markdownContentRaw()` (for transclusion only)

**Dependencies**: None -- first phase.

**Verification**: Compiles via `./gradlew thorgCore:compileKotlinJvm`.

---

### Phase B: Wire Model into VSCInternalAPI

**Goal**: Make `WikiLinkResolverModel` accessible via `thorgKernel.api.vsc.wikiLinkResolver`.

**Files to modify**:

1. **`VSCInternalAPI.kt`** (`kernel/itnernalApi/vsc/`)
   - Add: `val wikiLinkResolver: WikiLinkResolverModel`

2. **`VSCInternalAPIImpl.kt`** (`kernel/impl/internalApi/vsc/`)
   - Add: `override val wikiLinkResolver: WikiLinkResolverModel` as constructor parameter

3. **`ThorgKernelBuilder.kt`** (`kernel/lifecycle/init/`)
   - After existing `wikiLinkAutoCompleteModel` creation (~line 481-483), add:
     ```
     val wikiLinkResolverModel = WikiLinkResolverModelImpl(noteNameIndex = noteNameIndex)
     ```
   - Update `VSCInternalAPIImpl` constructor call (~line 484-487) to pass `wikiLinkResolver = wikiLinkResolverModel`
   - Add import for `WikiLinkResolverModelImpl`

**Dependencies**: Phase A complete.

**Verification**: Compiles via `./gradlew thorgCore:compileKotlinJvm`.

---

### Phase C: URL Constants

**Goal**: Define URL paths for the 2 endpoints.

**File to modify**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`

Add inside the `VSC.PerView` object (after `ActiveMarkdownEditor`):

```kotlin
/** Wiki link resolution endpoints for WYSIWYG editor. */
object WikiLinkResolver {
    const val PATH = "${PerView.PATH}/wiki-link-resolver"

    object Suffix {
        /** Suffix for metadata resolution. */
        const val METADATA = "/metadata"
        /** Suffix for transclusion content resolution. */
        const val TRANSCLUSION_CONTENT = "/transclusion-content"
    }
}
```

Full endpoint paths will be:
- `/vsc/api/per-view/wiki-link-resolver/metadata`
- `/vsc/api/per-view/wiki-link-resolver/transclusion-content`

**Dependencies**: None (can be done in parallel with Phase A).

**Verification**: Compiles via `./gradlew thorgServer:compileKotlin`.

---

### Phase D: API DTOs

**Goal**: Create request and response DTOs for the HTTP layer.

**Files to create**:

1. **`source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vsc/WikiLinkResolverApiRequest.kt`**
   - Package: `com.thorg.serverInterface.data.request.vsc`
   - `@Serializable @Serdeable @Introspected data class WikiLinkResolverApiRequest(val target: String, val alias: String? = null, val selectedNoteId: String? = null)`
   - Implements `AsgardSerializable` with `toJson()` (following existing pattern in `ByExactNameApiRequest`)

2. **`source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/WikiLinkResolverMetadataApiResponse.kt`**
   - Package: `com.thorg.serverInterface.data.response.vsc`
   - Contains:
     - `@Serializable @Serdeable data class WikiLinkResolverMetadataApiResponse(val items: List<WikiLinkResolvedNoteApiItem>)`
     - `@Serializable @Serdeable data class WikiLinkResolvedNoteApiItem(val title: String, val id: String, val vaultName: String, val path: String)`
   - Extension function: `List<WikiLinkResolvedNote>.toMetadataApiResponse(): WikiLinkResolverMetadataApiResponse`

3. **`source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/WikiLinkResolverTransclusionApiResponse.kt`**
   - Package: `com.thorg.serverInterface.data.response.vsc`
   - Contains:
     - `@Serializable @Serdeable data class WikiLinkResolverTransclusionApiResponse(val items: List<WikiLinkResolvedTransclusionApiItem>)`
     - `@Serializable @Serdeable data class WikiLinkResolvedTransclusionApiItem(val title: String, val id: String, val vaultName: String, val path: String, val rawMarkdownWithoutFrontmatter: String)`
   - Extension function: `List<WikiLinkResolvedTransclusion>.toTransclusionApiResponse(): WikiLinkResolverTransclusionApiResponse`

**Note**: No `@SerdeImport` registration needed in `SerdeConfiguration.kt` because these DTOs live in `thorgServer` (same compile unit) and use `@Serdeable` directly. `@SerdeImport` is only needed for deep-library classes (from `thorgCore`, `asgard`, etc.) that use `@Serializable` without `@Serdeable`.

**Dependencies**: Phase A (for domain result types used in mapping extension functions).

**Verification**: Compiles via `./gradlew thorgServer:compileKotlin`.

---

### Phase E: Controller

**Goal**: Create the thin controller that routes HTTP requests to the model.

**File to create**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/WikiLinkResolverController.kt`

Pattern follows `MarkdownEditorAutoCompleteController` exactly:

```kotlin
@Controller(ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH)
class WikiLinkResolverController(
    private val thorgKernel: ThorgKernel,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(WikiLinkResolverController::class)

    @Post(ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA)
    suspend fun getMetadata(@Body request: WikiLinkResolverApiRequest): WikiLinkResolverMetadataApiResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.wikiLinkResolver
                .getMetadataForWikiLink(request.target, request.selectedNoteId)
                .toMetadataApiResponse()
        }

    @Post(ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT)
    suspend fun getTransclusionContent(@Body request: WikiLinkResolverApiRequest): WikiLinkResolverTransclusionApiResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.wikiLinkResolver
                .getTransclusionContent(request.target, request.selectedNoteId)
                .toTransclusionApiResponse()
        }
}
```

Key points:
- NO Operations interface (VSC controllers do not use them -- confirmed by examining existing `MarkdownEditorAutoCompleteController` and `MarkdownEditorChangeController`).
- `@Post` annotations are directly on the controller methods.
- Controller receives API DTOs, extracts domain parameters, calls model, maps result back to API DTOs.
- `alias` from the request is intentionally NOT passed to the model (per task spec: "alias is passed through in the request but does NOT affect note lookup").

**Dependencies**: Phases B, C, D.

**Verification**: Compiles via `./gradlew thorgServer:compileKotlin`.

---

### Phase F: Unit Tests for Model

**Goal**: Thorough unit tests for `WikiLinkResolverModelImpl`.

**File to create**: `source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkResolverModelImplTest.kt`

Test class extends `AsgardDescribeSpec`. Uses a mock/fake `NoteNameIndex` that returns controlled Note objects.

**Test scenarios** (GIVEN/WHEN/THEN structure):

1. **GIVEN** a single note matching the target name
   **WHEN** `getMetadataForWikiLink` is called
   **THEN** returns a single-element list with correct title, id, vaultName, path

2. **GIVEN** multiple notes across vaults matching the target name
   **WHEN** `getMetadataForWikiLink` is called
   **THEN** returns a list with one entry per matching note

3. **GIVEN** no notes match the target name
   **WHEN** `getMetadataForWikiLink` is called
   **THEN** returns an empty list

4. **GIVEN** multiple notes match AND `selectedNoteId` is provided
   **WHEN** `getMetadataForWikiLink` is called with `selectedNoteId`
   **THEN** returns only the note matching that ID

5. **GIVEN** `selectedNoteId` is provided but no note has that ID
   **WHEN** `getMetadataForWikiLink` is called
   **THEN** returns an empty list

6. **GIVEN** target name has mixed case
   **WHEN** `getMetadataForWikiLink` is called
   **THEN** lookup uses lowercase (verifying `target.lowercase()` is passed to `notesForName`)

7. **GIVEN** a note matching the target
   **WHEN** `getTransclusionContent` is called
   **THEN** returns metadata fields + `rawMarkdownWithoutFrontmatter` from `note.markdownContentRaw()`

8. **GIVEN** a stub note (empty markdown content)
   **WHEN** `getTransclusionContent` is called
   **THEN** returns entry with empty `rawMarkdownWithoutFrontmatter`

**Test infrastructure note**: The model only depends on `NoteNameIndex`. Create a minimal test double (fake/mock) for `NoteNameIndex` that returns pre-configured `Note` objects. For `Note`, check if there's an existing test factory in `thorgCoreTestTools` (like `TestNoteFactory`) or create minimal mock notes. Use `io.mockk:mockk` if available in test dependencies, otherwise use a simple fake implementation.

**Dependencies**: Phase A complete (model to test).

**Verification**: `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.itnernalApi.vsc.WikiLinkResolverModelImplTest"`

---

### Phase G: Integration Tests for Controller

**Goal**: Integration tests verifying the controller is wired correctly in Micronaut context.

**File to create**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/WikiLinkResolverControllerIntegTest.kt`

Extends `MicronautAsgardDescribeSpec`. Uses `isIntegTestEnabled()` guard. Follows the exact pattern of `MarkdownEditorAutoCompleteControllerIntegTest`.

**Test scenarios**:

1. **GIVEN** controller is registered in Micronaut context
   **THEN** `WikiLinkResolverController` bean is present

2. **GIVEN** URL constants are defined
   **THEN** METADATA suffix is `/metadata`
   **AND** full metadata endpoint path is `/vsc/api/per-view/wiki-link-resolver/metadata`

3. **GIVEN** URL constants are defined
   **THEN** TRANSCLUSION_CONTENT suffix is `/transclusion-content`
   **AND** full transclusion endpoint path is `/vsc/api/per-view/wiki-link-resolver/transclusion-content`

4. **GIVEN** notes exist in test workspace
   **WHEN** POST to metadata endpoint with matching target
   **THEN** returns 200 OK with response containing `items`

5. **GIVEN** notes exist in test workspace
   **WHEN** POST to transclusion endpoint with matching target
   **THEN** returns 200 OK with response containing `items`

6. **GIVEN** test notes in workspace
   **WHEN** querying metadata by test note name
   **THEN** response contains expected fields: title, id, vaultName, path

**Dependencies**: Phases B, C, D, E all complete.

**Verification**: `export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.vsc.WikiLinkResolverControllerIntegTest"`

---

### Phase H: Final Verification

**Goal**: Ensure all existing tests pass.

**Steps**:
1. Run full Kotlin build: `./gradlew buildLibs > .tmp/buildLibs.out 2>&1`
2. Run all JVM tests: `./gradlew jvmTest > .tmp/jvmTest.out 2>&1`
3. Run TS compile & test from `source/app/thorg-vscode`: `./compile.sh > .tmp/compile.out 2>&1 && npm run test > .tmp/test.out 2>&1`
4. Verify no regressions.

**Dependencies**: All previous phases.

---

## Recommended Implementation Order

```
Phase A (domain types + model) ──> Phase B (wiring) ──> Phase F (model unit tests)
                                                              |
Phase C (URL constants) ────────────────────────────────> Phase E (controller)
                                                              |
Phase D (API DTOs) ────────────────────────────────────> Phase E (controller)
                                                              |
                                                         Phase G (controller integ tests)
                                                              |
                                                         Phase H (final verification)
```

Practical sequential order: **A -> B -> C -> D -> E -> F -> G -> H**

(F can be done before E if desired, but doing it after E allows a single compile check.)

---

## Files Summary

### Files to Create (6)

| # | File | Purpose |
|---|------|---------|
| 1 | `thorgCore/src/jvmMain/.../kernel/itnernalApi/vsc/WikiLinkResolverModel.kt` | Model interface + impl + domain result types |
| 2 | `thorgServer/src/main/.../serverInterface/data/request/vsc/WikiLinkResolverApiRequest.kt` | API request DTO |
| 3 | `thorgServer/src/main/.../serverInterface/data/response/vsc/WikiLinkResolverMetadataApiResponse.kt` | API metadata response DTO + mapping |
| 4 | `thorgServer/src/main/.../serverInterface/data/response/vsc/WikiLinkResolverTransclusionApiResponse.kt` | API transclusion response DTO + mapping |
| 5 | `thorgServer/src/main/.../server/controller/vsc/WikiLinkResolverController.kt` | Thin HTTP controller |
| 6 | `thorgCore/src/jvmTest/.../kernel/itnernalApi/vsc/WikiLinkResolverModelImplTest.kt` | Model unit tests |
| 7 | `thorgServer/src/test/.../server/controller/vsc/WikiLinkResolverControllerIntegTest.kt` | Controller integration tests |

### Files to Modify (3)

| # | File | Change |
|---|------|--------|
| 1 | `VSCInternalAPI.kt` | Add `val wikiLinkResolver: WikiLinkResolverModel` |
| 2 | `VSCInternalAPIImpl.kt` | Add `override val wikiLinkResolver` constructor parameter |
| 3 | `ThorgKernelBuilder.kt` | Instantiate `WikiLinkResolverModelImpl`, pass to `VSCInternalAPIImpl` |

### Files NOT Modified

- `SerdeConfiguration.kt` -- NOT needed because DTOs use `@Serdeable` directly (they are in the same compile unit as the server)
- No `thorgCoreShared` changes -- DTOs are JVM-only

---

## Acceptance Criteria Verification

| Criterion | How Verified |
|-----------|-------------|
| Model has 2 methods matching contract | Code review of `WikiLinkResolverModel.kt` |
| Model uses `NoteNameIndex` to resolve notes | Code review + unit tests |
| `selectedNoteId` filtering works | Unit test #4 |
| Empty list returned when no match | Unit test #3 |
| Controller is thin (no business logic) | Code review: controller only maps DTOs and delegates |
| URL constants defined | Integ test #2, #3 |
| Model wired via `thorgKernel.api.vsc.wikiLinkResolver` | Integ test #1 |
| Unit tests for model | Phase F: 8 test scenarios |
| Integration tests for controller | Phase G: 6 test scenarios |
| All existing tests pass | Phase H: full build + test suite |

---

## Risks & Mitigations

| Risk | Mitigation |
|------|-----------|
| MockK or test doubles for `NoteNameIndex` might be complex | Check if `thorgCoreTestTools` provides note factories. `NoteNameIndex` is an interface so it can be faked with a simple map-backed implementation. |
| `Note` is a sealed interface -- hard to mock | Use existing test infrastructure (`TestNoteFactory` from `ThorgKernelDescribeSpec`) or check for test note implementations in the codebase. |
| `MicronautTestWorkspace` might not have notes with predictable names for integ tests | Use `micronautTestWorkspace.copied.searchTestNotes` (as seen in existing auto-complete integ test) or use a general search term. |
