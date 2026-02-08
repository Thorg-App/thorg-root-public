# Phase 02: API and Controller

## Objective
Create the HTTP API layer that exposes wiki-link auto-completion to the VSCode extension. This includes API types with `@OmniExport`, a method on `ThorgMarkdownEditorModel`, a Micronaut controller, and kernel wiring.

## Prerequisites
- Phase 01 complete (SearchIndex.lookupNoteNameOnly + AutoCompletionSearcher)

## Scope

### In Scope
- API request/response types in `thorgCoreShared` with `@OmniExport`
- New method on `ThorgMarkdownEditorModel` interface
- Implementation in `ThorgMarkdownEditorModelImpl`
- New `MarkdownEditorAutoCompleteController` in thorg-server
- Kernel wiring (AutoCompletionSearcher injection)
- Integration tests

### Out of Scope
- TypeScript client implementation (Phase 03)
- VSCode completion provider (Phase 03)

## Implementation Guidance

### 1. API Types in thorgCoreShared

**Location:** `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/autocomplete/`

```kotlin
// WikiLinkAutoCompletionRequest.kt
@OmniExport
@Serializable
data class WikiLinkAutoCompletionRequest(
    val query: String,  // Clean query string (e.g., "aut" from "[[aut")
)

// WikiLinkAutoCompletionResponse.kt
@OmniExport
@Serializable
data class WikiLinkAutoCompletionResponse(
    val items: List<WikiLinkCompletionItem>,
)

// WikiLinkCompletionItem.kt
@OmniExport
@Serializable
data class WikiLinkCompletionItem(
    val noteName: String,
    val noteId: String,
    val noteTitle: String,
    val vaultName: String,
    val vaultPath: String,
)
```

### 2. ThorgMarkdownEditorModel Interface

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt`

Add method:
```kotlin
/**
 * Get wiki-link auto-completion suggestions for the given query.
 *
 * @param request The auto-completion request containing the search query.
 * @return Response with prioritized completion items.
 */
suspend fun getWikiLinkCompletions(
    request: WikiLinkAutoCompletionRequest,
): WikiLinkAutoCompletionResponse
```

### 3. ThorgMarkdownEditorModelImpl

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

Add dependency and implement:
```kotlin
class ThorgMarkdownEditorModelImpl(
    // ... existing dependencies
    private val autoCompletionSearcher: AutoCompletionSearcher,
) : ThorgMarkdownEditorModel {

    override suspend fun getWikiLinkCompletions(
        request: WikiLinkAutoCompletionRequest,
    ): WikiLinkAutoCompletionResponse {
        val result = autoCompletionSearcher.search(request.query)
        return WikiLinkAutoCompletionResponse(
            items = result.items.map { it.toApiItem() }
        )
    }
}

private fun AutoCompletionItem.toApiItem() = WikiLinkCompletionItem(
    noteName = noteName,
    noteId = noteId,
    noteTitle = noteTitle,
    vaultName = vaultName,
    vaultPath = vaultPath,
)
```

### 4. Controller

**Location:** `thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorAutoCompleteController.kt`

```kotlin
@Controller(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH)
class MarkdownEditorAutoCompleteController(
    private val thorgKernel: ThorgKernel,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(MarkdownEditorAutoCompleteController::class)

    @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.WIKI_LINK_COMPLETIONS)
    suspend fun getWikiLinkCompletions(
        @Body request: WikiLinkAutoCompletionRequest,
    ): WikiLinkAutoCompletionResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.activeMarkdownEditor.getWikiLinkCompletions(request)
        }
}
```

### 5. Server Constants

**Location:** `thorgServerInterface/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`

Add constant:
```kotlin
object Suffix {
    // ... existing
    const val WIKI_LINK_COMPLETIONS = "/wiki-link-completions"
}
```

### 6. Kernel Wiring

**Location:** `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

Wire `AutoCompletionSearcher` and inject into `ThorgMarkdownEditorModelImpl`:
```kotlin
// Create AutoCompletionSearcher
val autoCompletionSearcher = AutoCompletionSearcherImpl(
    searchIndex = searchIndex,
    parallelExecutor = ParallelExecutor.standard(),
    outFactory = outFactory,
)

// Update ThorgMarkdownEditorModelImpl constructor call
val thorgMarkdownEditorModel = ThorgMarkdownEditorModelImpl(
    // ... existing params
    autoCompletionSearcher = autoCompletionSearcher,
)
```

### 7. Integration Tests

**Location:** `thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorAutoCompleteControllerTest.kt`

Test scenarios:
- Basic completion request returns results
- Empty query returns recently visited notes
- Results are deduplicated by note name
- Results respect priority ordering
- Response includes vault info

## Acceptance Criteria
- [ ] API types compile and have TypeScript definitions generated
- [ ] `ThorgMarkdownEditorModel.getWikiLinkCompletions()` method exists
- [ ] Controller endpoint responds to POST requests
- [ ] Kernel wiring complete (no runtime errors)
- [ ] Integration tests pass
- [ ] Build succeeds: `./gradlew buildLibs`
- [ ] Server starts successfully: verify endpoint accessible

## Notes
- Follow existing controller patterns (see `MarkdownEditorChangeController.kt`)
- Use `withRequestContext(out)` wrapper for proper error handling
- API types must be in `thorgCoreShared` for TypeScript export
- Add `@AnchorPoint` to controller for documentation linking
