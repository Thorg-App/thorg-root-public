# SRP Analysis - Phase 02 API and Controller

## Assessment: **FIXED**

## Findings

### 1. API Types (`WikiLinkAutoCompleteApi.kt`) - SRP COMPLIANT

The API types file contains three related data classes:
- `WikiLinkAutoCompleteApiRequest` - request DTO
- `WikiLinkAutoCompleteApiResponse` - response DTO
- `WikiLinkCompletionItem` - item within response

**Verdict**: These are pure data transfer objects with a single cohesive responsibility (defining the API contract for wiki-link auto-completion). They change together when the API contract changes. **No violation.**

### 2. Controller (`MarkdownEditorAutoCompleteController.kt`) - SRP COMPLIANT

The controller:
- Has a single endpoint (`POST /auto-complete`)
- Contains no business logic
- Now delegates to `thorgKernel.api.vsc.wikiLinkAutoComplete.getAutoCompleteSuggestions(request)`
- Follows the same thin-controller pattern as `MarkdownEditorChangeController`

**Verdict**: The controller's sole responsibility is HTTP request/response handling. Business logic is properly delegated to the model layer. **No violation.**

### 3. ThorgMarkdownEditorModel Interface - **SRP VIOLATION DETECTED AND FIXED**

The interface previously had **two distinct responsibilities**:

**Responsibility A - Markdown Editor Synchronization:**
- `handleChangeFromNative()` - sync from native editor to webview
- `handleChangeFromWebview()` - sync from webview to native editor

**Responsibility B - Auto-Completion Search:**
- `getAutoCompleteSuggestions()` - wiki-link auto-completion (NOW REMOVED)

These were **different axes of change**:
- Markdown sync changes when: echo detection, content hashing, file writing, event emission evolves
- Auto-completion changes when: search algorithm, ranking, result format evolves

### 4. ThorgMarkdownEditorModelImpl - **SRP VIOLATION FIXED**

The `autoCompletionSearcher` dependency and `getAutoCompleteSuggestions()` method have been removed. The implementation now focuses solely on markdown editor synchronization.

## Root Cause Analysis

The violation occurred because:
1. The existing controller path (`/vsc/api/per-view/active-markdown-editor/`) was reused for auto-complete
2. This led to reusing `ThorgMarkdownEditorModel` as the entry point
3. However, **URL path proximity does not imply responsibility cohesion**

The auto-completion feature:
- Is called from the markdown editor context (hence the URL path makes sense)
- But is NOT about "synchronizing markdown content between editors"
- It is about "searching for notes to link to"

## Fixes Applied

### Fix 1: Create dedicated interface for auto-completion in the VSC API layer

**New File:** `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/WikiLinkAutoCompleteModel.kt`

```kotlin
package com.thorg.core.kernel.itnernalApi.vsc

import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse

/**
 * Model for wiki-link auto-completion suggestions.
 *
 * Provides note suggestions as the user types wiki-links (e.g., after `[[`).
 * Delegates to the search infrastructure for actual query execution.
 */
interface WikiLinkAutoCompleteModel {
    /**
     * Get wiki-link auto-completion suggestions based on a query.
     *
     * Searches across note names and content with relevance-based ranking.
     * For empty queries, returns recently visited notes.
     *
     * @param request The auto-completion request containing the search query.
     * @return Response containing matching note suggestions.
     */
    suspend fun getAutoCompleteSuggestions(
        request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse
}
```

### Fix 2: Create implementation that delegates to AutoCompletionSearcher

**New File:** `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/WikiLinkAutoCompleteModelImpl.kt`

```kotlin
package com.thorg.core.kernel.impl.internalApi.vsc

import com.thorg.core.kernel.itnernalApi.vsc.WikiLinkAutoCompleteModel
import com.thorg.core.search.autocomplete.AutoCompletionSearcher
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse
import com.thorg.core.shared.vsc.WikiLinkCompletionItem

/**
 * Implementation of [WikiLinkAutoCompleteModel].
 *
 * Thin adapter that converts between API types and search infrastructure types.
 */
class WikiLinkAutoCompleteModelImpl(
    private val autoCompletionSearcher: AutoCompletionSearcher,
) : WikiLinkAutoCompleteModel {

    override suspend fun getAutoCompleteSuggestions(
        request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse {
        val result = autoCompletionSearcher.search(
            query = request.query,
            maxResults = request.maxResults,
        )
        return WikiLinkAutoCompleteApiResponse(
            items = result.items.map { item ->
                WikiLinkCompletionItem(
                    noteName = item.noteName,
                    noteId = item.noteId,
                    noteTitle = item.noteTitle,
                    vaultName = item.vaultName,
                    vaultPath = item.vaultPath,
                )
            }
        )
    }
}
```

### Fix 3: Add WikiLinkAutoCompleteModel to VSCInternalAPI

**Modified:** `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/VSCInternalAPI.kt`

Added new property:
```kotlin
val wikiLinkAutoComplete: WikiLinkAutoCompleteModel
```

### Fix 4: Remove auto-completion from ThorgMarkdownEditorModel interface

**Modified:** `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt`

Removed the `getAutoCompleteSuggestions()` method and related imports.

### Fix 5: Remove auto-completion from ThorgMarkdownEditorModelImpl

**Modified:** `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

Removed:
- `AutoCompletionSearcher` constructor parameter
- `getAutoCompleteSuggestions()` method implementation
- Related imports

### Fix 6: Update controller to use the new model

**Modified:** `/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorAutoCompleteController.kt`

Changed from:
```kotlin
thorgKernel.api.vsc.activeMarkdownEditor.getAutoCompleteSuggestions(request)
```
To:
```kotlin
thorgKernel.api.vsc.wikiLinkAutoComplete.getAutoCompleteSuggestions(request)
```

### Fix 7: Wire up new implementation in ThorgKernelBuilder

**Modified:** `/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

- Removed `autoCompletionSearcher` parameter from `ThorgMarkdownEditorModelImpl` constructor
- Created new `WikiLinkAutoCompleteModelImpl` with `autoCompletionSearcher` dependency
- Updated `VSCInternalAPIImpl` to accept the new `wikiLinkAutoComplete` parameter

### Fix 8: Update tests

**Modified:** `/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`

Removed all `autoCompletionSearcher` mock declarations and constructor parameters from 12 test cases.

## Verification

**Build Status:** PASSED

```
./gradlew buildLibs
BUILD SUCCESSFUL
```

## Summary

The SRP violation has been fixed by:

1. **Separating concerns**: Wiki-link auto-completion now has its own dedicated model (`WikiLinkAutoCompleteModel`) separate from markdown editor synchronization (`ThorgMarkdownEditorModel`)

2. **Clear responsibility boundaries**:
   - `ThorgMarkdownEditorModel`: Synchronizing markdown content between editors (echo detection, content hashing, file writing, event emission)
   - `WikiLinkAutoCompleteModel`: Providing wiki-link auto-completion suggestions (search, ranking, result formatting)

3. **Single axis of change**: Each model now changes for one reason only, making the codebase more maintainable and easier to reason about

The URL path (`/vsc/api/per-view/active-markdown-editor/auto-complete`) is preserved as it makes sense from the user's perspective (auto-completion is used while editing markdown), but the internal architecture properly separates the responsibilities.
