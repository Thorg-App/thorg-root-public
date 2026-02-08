# Implementation Plan: Phase 02 - API and Controller for Wiki-Link Auto-Completion

## 1. Problem Understanding

### Goal
Create the HTTP API layer that exposes wiki-link auto-completion functionality (implemented in Phase 01) to the VSCode extension.

### Key Requirements
1. Define API request/response types in `thorgCoreShared` with `@OmniExport` for cross-platform compatibility
2. Add auto-completion method to `ThorgMarkdownEditorModel` interface
3. Implement the method in `ThorgMarkdownEditorModelImpl`
4. Create a new `MarkdownEditorAutoCompleteController` in thorg-server
5. Wire `AutoCompletionSearcher` into the kernel
6. Add integration tests

### Constraints
- Follow existing patterns (controller structure, API types, kernel wiring)
- Use `@OmniExport` and `@Serializable` annotations for API types
- Use the same controller base path as existing markdown editor endpoints
- Register new API types in `SerdeConfiguration` for Micronaut serialization

### Assumptions
- Phase 01 `AutoCompletionSearcher` is fully functional and tested
- The endpoint will be called synchronously (not SSE)
- Response maps directly from `AutoCompletionResult` fields

---

## 2. High-Level Architecture

### Component Flow
```
VSCode Extension (TS)
       |
       | HTTP POST /vsc/api/per-view/active-markdown-editor/auto-complete
       v
MarkdownEditorAutoCompleteController
       |
       | thorgKernel.api.vsc.activeMarkdownEditor.getAutoCompleteSuggestions(request)
       v
ThorgMarkdownEditorModelImpl
       |
       | autoCompletionSearcher.search(query, maxResults)
       v
AutoCompletionSearcherImpl (Phase 01)
       |
       v
AutoCompletionResult -> WikiLinkAutoCompleteApiResponse
```

### Key Interfaces

**Request**: `WikiLinkAutoCompleteApiRequest`
- `query: String` - The search query

**Response**: `WikiLinkAutoCompleteApiResponse`
- `items: List<WikiLinkCompletionItem>` - Completion suggestions

**Completion Item**: `WikiLinkCompletionItem`
- `noteName: String`
- `noteId: String`
- `noteTitle: String`
- `vaultName: String`
- `vaultPath: String`

---

## 3. Implementation Phases

### Phase 2.1: API Types in thorgCoreShared

**Goal**: Define the API request/response types that will be shared between server and client.

**File to Create**: `/source/libraries/kotlin-mp/thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/WikiLinkAutoCompleteApi.kt`

**Key Implementation Details**:
```kotlin
@OmniExport
@Serializable
data class WikiLinkAutoCompleteApiRequest(
    val query: String,
    val maxResults: Int = 20,
)

@OmniExport
@Serializable
data class WikiLinkAutoCompleteApiResponse(
    val items: List<WikiLinkCompletionItem>,
)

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

**Dependencies**: None

**Verification**:
- Build `thorgCoreShared` module: `./gradlew thorgCoreShared:compileKotlinJvm`
- Verify JS compilation: `./gradlew thorgCoreShared:compileKotlinJs`

---

### Phase 2.2: Model Interface Extension

**Goal**: Add auto-completion method to `ThorgMarkdownEditorModel` interface.

**File to Modify**: `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt`

**Key Changes**:
```kotlin
interface ThorgMarkdownEditorModel {
    // ... existing methods ...

    /**
     * Get wiki-link auto-completion suggestions based on a query.
     *
     * @param request The auto-completion request containing the search query.
     * @return Response containing matching note suggestions.
     */
    suspend fun getAutoCompleteSuggestions(
        request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse
}
```

**Dependencies**: Phase 2.1 (API types must exist)

**Verification**:
- Build `thorgCore` module: `./gradlew thorgCore:compileKotlinJvm`
- Existing tests should still pass

---

### Phase 2.3: Model Implementation

**Goal**: Implement the auto-completion method in `ThorgMarkdownEditorModelImpl`.

**File to Modify**: `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

**Key Changes**:

1. Add `AutoCompletionSearcher` as constructor dependency
2. Implement `getAutoCompleteSuggestions`:

```kotlin
class ThorgMarkdownEditorModelImpl(
    private val echoCache: MarkdownEchoCache,
    private val vaultRegistry: VaultRegistry,
    private val eventEmitter: EventEmitter,
    private val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
    private val autoCompletionSearcher: AutoCompletionSearcher,  // NEW
    outFactory: OutFactory,
    private val config: MarkdownEditorConfig = MarkdownEditorConfig(),
) : ThorgMarkdownEditorModel {

    override suspend fun getAutoCompleteSuggestions(
        request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse {
        val result = autoCompletionSearcher.search(
            query = request.query,
            maxResults = request.maxResults,
        )
        return result.toApiResponse()
    }

    // Private extension for conversion
    private fun AutoCompletionResult.toApiResponse(): WikiLinkAutoCompleteApiResponse {
        return WikiLinkAutoCompleteApiResponse(
            items = items.map { it.toApiItem() }
        )
    }

    private fun AutoCompletionItem.toApiItem(): WikiLinkCompletionItem {
        return WikiLinkCompletionItem(
            noteName = noteName,
            noteId = noteId,
            noteTitle = noteTitle,
            vaultName = vaultName,
            vaultPath = vaultPath,
        )
    }
}
```

**Dependencies**: Phase 2.2

**Verification**:
- Build `thorgCore` module: `./gradlew thorgCore:compileKotlinJvm`

---

### Phase 2.4: Kernel Wiring

**Goal**: Wire `AutoCompletionSearcher` into the kernel so `ThorgMarkdownEditorModelImpl` can use it.

**File to Modify**: `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

**Key Changes**:

1. Create `SearchRequestConverterImpl` instance (follows existing pattern in `SearchRequestProcessorImpl`)
2. Create `AutoCompletionSearcherImpl` instance
3. Pass `autoCompletionSearcher` to `ThorgMarkdownEditorModelImpl`

Location in `build()` method - after `searchIndex` and `searchRequestProcessor` creation:

```kotlin
// Existing code:
val searchRequestProcessor = SearchRequestProcessorImpl(searchIndex, outFactory)

// NEW: Create AutoCompletionSearcher
val searchRequestConverter = SearchRequestConverterImpl(outFactory)
val autoCompletionSearcher = AutoCompletionSearcherImpl(
    searchIndex = searchIndex,
    searchRequestConverter = searchRequestConverter,
    outFactory = outFactory,
)

// Update ThorgMarkdownEditorModelImpl construction (add autoCompletionSearcher):
val thorgMarkdownEditorModel = ThorgMarkdownEditorModelImpl(
    echoCache = markdownEchoCache,
    vaultRegistry = vaultRegistry,
    eventEmitter = eventSystem,
    manualFileChangesEventEmitter = manualFileChangesEventEmitter,
    autoCompletionSearcher = autoCompletionSearcher,  // NEW
    outFactory = outFactory,
    config = markdownEditorConfig,
)
```

**Dependencies**: Phase 2.3

**Verification**:
- Build entire project: `./gradlew buildLibs`
- Run existing kernel tests to ensure nothing broke

---

### Phase 2.5: URL Constants

**Goal**: Add URL constant for the new endpoint.

**File to Modify**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`

**Key Changes**:
Add new suffix within `VSC.PerView.ActiveMarkdownEditor.Suffix`:

```kotlin
object ActiveMarkdownEditor {
    const val PATH = "${PerView.PATH}/active-markdown-editor"

    object Suffix {
        const val CHANGE_FROM_NATIVE = "/change-from-native"
        const val CHANGE_FROM_WEBVIEW = "/change-from-webview"
        const val AUTO_COMPLETE = "/auto-complete"  // NEW
    }
}
```

**Dependencies**: None

**Verification**:
- Build `thorgServer` module

---

### Phase 2.6: Controller Implementation

**Goal**: Create the HTTP controller that exposes the auto-completion endpoint.

**File to Create**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorAutoCompleteController.kt`

**Key Implementation**:
```kotlin
package com.thorg.server.controller.vsc

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse
import com.thorg.server.context.withRequestContext
import com.thorg.serverInterface.ThorgServerConstants
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

/**
 * Controller for wiki-link auto-completion in markdown editors.
 *
 * Provides suggestions for wiki-links as the user types, searching across
 * note names and content with relevance-based ranking.
 */
@Controller(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH)
class MarkdownEditorAutoCompleteController(
    private val thorgKernel: ThorgKernel,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(MarkdownEditorAutoCompleteController::class)

    /**
     * Get wiki-link auto-completion suggestions.
     *
     * Executes multiple parallel queries against the search index with
     * different time filters and priority tiers to provide relevant suggestions.
     */
    @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.AUTO_COMPLETE)
    suspend fun getAutoCompleteSuggestions(
        @Body request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.activeMarkdownEditor.getAutoCompleteSuggestions(request)
        }
}
```

**Dependencies**: Phases 2.1, 2.4, 2.5

**Verification**:
- Build `thorgServer` module: `./gradlew thorgServer:compileKotlin`

---

### Phase 2.7: Serde Configuration

**Goal**: Register new API types for Micronaut serialization.

**File to Modify**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SerdeConfiguration.kt`

**Key Changes**:
Add `@SerdeImport` annotations:

```kotlin
@SerdeImport(WikiLinkAutoCompleteApiRequest::class)
@SerdeImport(WikiLinkAutoCompleteApiResponse::class)
@SerdeImport(WikiLinkCompletionItem::class)
// ... existing imports ...
@Singleton
class SerdeConfiguration
```

**Dependencies**: Phase 2.1

**Verification**:
- Build `thorgServer` module

---

### Phase 2.8: Integration Tests

**Goal**: Add integration tests for the new controller endpoint.

**File to Create**: `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorAutoCompleteControllerIntegTest.kt`

**Test Scenarios**:
1. Controller is registered in Micronaut context
2. URL constants follow expected pattern
3. POST to auto-complete endpoint returns successful response
4. Empty query returns recently visited notes
5. Query with matching notes returns results
6. Results contain expected fields (noteName, noteId, vaultName, vaultPath)
7. Results respect maxResults limit

**Key Test Structure** (following existing pattern):
```kotlin
@OptIn(ExperimentalKotest::class)
class MarkdownEditorAutoCompleteControllerIntegTest : MicronautAsgardDescribeSpec({

    describe("MarkdownEditorAutoCompleteController").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN controller is registered in Micronaut context") {
            it("THEN MarkdownEditorAutoCompleteController is available") {
                // Verify bean exists
            }
        }

        describe("GIVEN URL constants are defined") {
            it("THEN AUTO_COMPLETE suffix follows expected pattern") {
                ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.AUTO_COMPLETE shouldBe
                    "/auto-complete"
            }
        }

        describe("GIVEN notes exist in workspace") {
            describe("WHEN POST to auto-complete endpoint with matching query") {
                it("THEN returns response with matching items") {
                    // Test actual HTTP request
                }
            }

            describe("WHEN POST with empty query") {
                it("THEN returns recently visited notes") {
                    // Test empty query behavior
                }
            }

            describe("WHEN POST with maxResults limit") {
                it("THEN respects the limit") {
                    // Test limiting
                }
            }
        }
    }
})
```

**Dependencies**: All previous phases

**Verification**:
- Run integration tests: `ASGARD_RUN_INTEG_TESTS=true ./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.vsc.MarkdownEditorAutoCompleteControllerIntegTest"`

---

## 4. Technical Considerations

### Error Handling Strategy
- The controller uses `withRequestContext` which provides standard request-level error handling
- `AutoCompletionSearcherImpl` already handles individual query failures gracefully (returns empty for failed queries)
- Timeout handling is built into Phase 01 (5-second timeout, returns empty on timeout)

### Performance Considerations
- Auto-completion is a synchronous POST request (not SSE)
- Response time is bounded by the 5-second timeout in `AutoCompletionSearcherImpl`
- Results are already limited by `maxResults` parameter (default 20)

### Thread Safety
- `AutoCompletionSearcherImpl` is thread-safe (uses coroutines)
- No mutable state in the new controller
- Follows existing patterns that are already thread-safe

---

## 5. Testing Strategy

### Unit Tests
- Model layer: `ThorgMarkdownEditorModelImplTest` - add tests for `getAutoCompleteSuggestions`
- Conversion logic: Verify `AutoCompletionResult` to `WikiLinkAutoCompleteApiResponse` mapping

### Integration Tests
- Controller endpoint tests using `MicronautAsgardDescribeSpec`
- Verify end-to-end flow from HTTP request to response

### Edge Cases to Test
1. Empty query string
2. Query with no matches
3. Query with matches in both name and content
4. Response with maxResults limit exceeded
5. Special characters in query string

---

## 6. Files Summary

### Files to Create
| File Path | Description |
|-----------|-------------|
| `thorgCoreShared/src/commonMain/.../vsc/WikiLinkAutoCompleteApi.kt` | API request/response types |
| `thorgServer/src/main/.../controller/vsc/MarkdownEditorAutoCompleteController.kt` | HTTP controller |
| `thorgServer/src/test/.../controller/vsc/MarkdownEditorAutoCompleteControllerIntegTest.kt` | Integration tests |

### Files to Modify
| File Path | Change Description |
|-----------|-------------------|
| `thorgCore/.../itnernalApi/vsc/ThorgMarkdownEditorModel.kt` | Add `getAutoCompleteSuggestions` method |
| `thorgCore/.../impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt` | Implement `getAutoCompleteSuggestions`, add `AutoCompletionSearcher` dependency |
| `thorgCore/.../lifecycle/init/ThorgKernelBuilder.kt` | Wire `AutoCompletionSearcher` into kernel |
| `thorgServerInterface/ThorgServerConstants.kt` | Add `AUTO_COMPLETE` URL constant |
| `thorgServer/config/SerdeConfiguration.kt` | Register new API types for Micronaut serialization |

---

## 7. Acceptance Criteria

1. **API Types Compile**: `WikiLinkAutoCompleteApiRequest`, `WikiLinkAutoCompleteApiResponse`, and `WikiLinkCompletionItem` compile for both JVM and JS targets
2. **Endpoint Accessible**: POST to `/vsc/api/per-view/active-markdown-editor/auto-complete` returns 200 OK
3. **Response Structure**: Response contains `items` array with proper fields
4. **Empty Query**: Empty query returns recently visited notes
5. **Matching Query**: Query matching note names returns relevant results
6. **MaxResults**: Response respects `maxResults` parameter
7. **Integration Tests Pass**: All new integration tests pass
8. **No Regressions**: Existing tests continue to pass

---

## 8. Open Questions / Decisions Needed

None - all key decisions have been made in the high-level design:
- Endpoint location confirmed
- Request/response structure confirmed
- Implementation approach follows existing patterns
