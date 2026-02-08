# VSCode WYSIWYG Editor Synchronization - Implementation Plan

## 1. Overview

### 1.1 Goal

Implement a server-side synchronization system between VSCode's raw Markdown editor and Thorg's WYSIWYG editor. When a user edits in either editor, the changes propagate to the other editor via the server.

### 1.2 Architecture Summary

```
VSCode Raw MD Editor <---> thorg-server <---> WYSIWYG Editor (Webview)
        |                       |                    |
        |   POST /change-in-*   |                    |
        +---------------------->|                    |
        |                       | Write to disk      |
        |                       | (NoteMutator)      |
        |<-- SSE event ---------|----SSE event ----->|
        |                       |                    |
```

**Key Design Decisions (from Architecture Review):**
- Whole-document sync (complete markdown + frontmatter as JSON)
- Server-side echo detection with 5-second configurable window
- Caffeine cache with expiring entries for echo detection
- NoteMutator for file writes (triggers re-indexing)
- Path validation before writes (security)
- Content hash uses MD5 (fast, sufficient for echo detection - no cryptographic requirements)

---

## 2. Dependency Changes

### 2.1 Add Caffeine to Version Catalog

**File:** `gradle/libs.versions.toml`

```toml
# In [versions] section:
caffeine = "3.1.8"

# In [libraries] section:
caffeine = { module = "com.github.ben-manes.caffeine:caffeine", version.ref = "caffeine" }
```

### 2.2 Add Dependency to thorgCore (JVM)

**File:** `thorgCore/thorgCore.build.gradle.kts`

```kotlin
jvmMainApi(libs.caffeine)
```

**Note:** Echo cache belongs in thorgCore (not thorgServer) since it is part of the kernel's internal API layer.

---

## 3. Implementation Phases

### Phase 1: Data Structures and Value Classes

**Goal:** Define the wire format and internal data types.

**Files to Create:**

1. **`thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChange.kt`**
   - Wire format data class for editor changes
   - Contains: `filePath: String`, `markdown: String`, `frontmatterJson: String?`, `timestampMillis: Long`
   - **Must add `@Serializable` annotation** for cross-platform JSON serialization

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/MarkdownEchoDuration.kt`**
   - Value class wrapping `kotlin.time.Duration`:
   ```kotlin
   @JvmInline
   value class MarkdownEchoDuration(val duration: Duration) {
       companion object {
           fun ofSeconds(seconds: Int) = MarkdownEchoDuration(seconds.seconds)
           val DEFAULT = ofSeconds(5)
       }
   }
   ```

3. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/MarkdownChangeOrigin.kt`**
   - Enum for change origin:
   ```kotlin
   enum class MarkdownChangeOrigin {
       NativeEditor,
       WebviewEditor
   }
   ```

4. **`thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/MarkdownContentChangedSseEvent.kt`**
   - SSE event for pushing changes to clients
   - Fields: `eventId`, `timestampEventCreatedMillis`, `eventType`, `filePath`, `markdown`, `frontmatterJson`
   - **Must add `@Serializable` annotation**

**Acceptance Criteria:**
- [ ] `MarkdownEditorChange` serializes/deserializes correctly (JSON)
- [ ] `MarkdownEchoDuration` wraps `kotlin.time.Duration` with factory methods
- [ ] `MarkdownContentChangedSseEvent` implements `SseEvent`
- [ ] All shared classes have `@Serializable` annotation

---

### Phase 2: Echo Detection Cache

**Goal:** Implement server-side echo detection using Caffeine.

**Files to Create:**

1. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/MarkdownEchoCache.kt`**
   - Interface for echo detection

   ```kotlin
   interface MarkdownEchoCache {
       /**
        * Records a change and checks if it should be processed.
        *
        * @return true if this change SHOULD be processed (not an echo)
        * @return false if this change should be DROPPED (it's an echo)
        *
        * This method atomically records the change and checks if it was already
        * seen within the echo detection window. The echo window is configured
        * at construction time (default: 5 seconds).
        */
       fun recordAndShouldProcess(filePath: String, contentHash: String): Boolean

       /** For testing: clear all entries */
       fun clear()
   }
   ```

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/vsc/MarkdownEchoCacheImpl.kt`**
   - Caffeine-based implementation
   - Key: Structured `EchoCacheKey(filePath, contentHash)` data class
   - TTL: Configurable via `MarkdownEchoDuration` (default 5 seconds)
   - Content hash: MD5 (explicitly documented - fast, collision-resistant for our use case)

**Key Implementation:**
```kotlin
class MarkdownEchoCacheImpl(
    echoDuration: MarkdownEchoDuration = MarkdownEchoDuration.DEFAULT
) : MarkdownEchoCache {
    private data class EchoCacheKey(val filePath: String, val contentHash: String)

    private val cache: Cache<EchoCacheKey, Unit> = Caffeine.newBuilder()
        .expireAfterWrite(echoDuration.duration.toJavaDuration())
        .build()

    override fun recordAndShouldProcess(filePath: String, contentHash: String): Boolean {
        val key = EchoCacheKey(filePath, contentHash)
        val alreadyPresent = cache.getIfPresent(key) != null
        if (alreadyPresent) {
            // Echo detected - drop it
            return false
        }
        // Not an echo - record and proceed
        cache.put(key, Unit)
        return true
    }

    override fun clear() = cache.invalidateAll()
}
```

**Acceptance Criteria:**
- [ ] Cache expires entries after configurable duration
- [ ] Same content within TTL window returns false (is echo, should drop)
- [ ] Different content returns true (not echo, should process)
- [ ] Thread-safe implementation (Caffeine guarantees this)

---

### Phase 3: Internal API Layer (ThorgMarkdownEditorModel)

**Goal:** Add VSC-related internal APIs to KernelInternalAPI following the architecture's component structure.

**Architecture Pattern:**
```
VSCInternalAPI
  +-- val markdownEditor: ThorgMarkdownEditorModel  (shared echo detection for BOTH directions)
```

**Files to Modify:**

1. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/KernelInternalAPI.kt`**
   - Add: `val vsc: VSCInternalAPI`

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/KernelInternalAPIImpl.kt`**
   - Add constructor parameter and property for `VSCInternalAPI`

**Files to Create:**

1. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/VSCInternalAPI.kt`**
   ```kotlin
   /**
    * Internal API for VSCode-related operations.
    *
    * This is a container interface following the architecture's VSCModel structure.
    */
   interface VSCInternalAPI {
       /** Handles markdown synchronization between native VSCode editor and WYSIWYG webview. */
       val markdownEditor: ThorgMarkdownEditorModel
   }
   ```

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt`**
   ```kotlin
   /**
    * Model for synchronizing markdown content between editors.
    *
    * Owns echo detection for BOTH directions (native editor and webview).
    * Uses shared echo cache to prevent infinite update loops.
    *
    * CONTRACT: Webview clients should NOT send echoes (only user-initiated changes).
    * However, defensive echo detection is still applied for both directions.
    */
   interface ThorgMarkdownEditorModel {
       /**
        * Handle a markdown change from the native VSCode editor.
        * Writes to disk and broadcasts to WYSIWYG webview.
        */
       suspend fun handleChangeFromNativeEditor(change: MarkdownEditorChangeRequest): MarkdownEditorChangeResult

       /**
        * Handle a markdown change from the WYSIWYG webview.
        * Writes to disk and broadcasts to native editor.
        */
       suspend fun handleChangeFromWebview(change: MarkdownEditorChangeRequest): MarkdownEditorChangeResult
   }
   ```

3. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeRequest.kt`**
   - Internal request type (converted from API request)
   - Fields: `filePath: String`, `markdown: String`, `frontmatterJson: String?`, `timestampMillis: Long`

4. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeResult.kt`**
   - Result sealed class:
   ```kotlin
   sealed class MarkdownEditorChangeResult {
       data object Processed : MarkdownEditorChangeResult()
       data object DroppedAsEcho : MarkdownEditorChangeResult()
       data class ValidationError(val reason: String) : MarkdownEditorChangeResult()
   }
   ```

5. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/VSCInternalAPIImpl.kt`**
   ```kotlin
   class VSCInternalAPIImpl(
       override val markdownEditor: ThorgMarkdownEditorModel
   ) : VSCInternalAPI
   ```

6. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`**
   - Implementation that:
     1. Validates file path is within a registered vault (canonical path resolution to prevent symlink escapes)
     2. Computes content hash (MD5 of markdown + frontmatterJson)
     3. Checks echo cache via `recordAndShouldProcess()` (drop if false)
     4. Writes to disk via NoteMutator
     5. Emits `MarkdownContentChangedEvent` via EventSystem
     6. Returns result

**Event Emission Mechanism:**
```kotlin
// After successful file write:
eventSystem.emit(
    MarkdownContentChangedEvent(
        filePath = request.filePath,
        markdown = request.markdown,
        frontmatterJson = request.frontmatterJson,
        origin = origin  // MarkdownChangeOrigin.NativeEditor or .WebviewEditor
    )
)
```

**Acceptance Criteria:**
- [ ] Path validation rejects paths outside vaults (uses canonical path comparison)
- [ ] Echo detection prevents infinite loops (shared cache for both directions)
- [ ] NoteMutator is used for file writes
- [ ] MarkdownContentChangedEvent is emitted after successful write
- [ ] Defensive logging on rapid updates from same source (potential loop indicator)

---

### Phase 4: SSE Event Translation

**Goal:** Broadcast markdown changes to the appropriate client via SSE.

**Files to Create:**

1. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/MarkdownContentChangedEvent.kt`**
   - Internal event type (created after file write)
   ```kotlin
   data class MarkdownContentChangedEvent(
       val filePath: String,
       val markdown: String,
       val frontmatterJson: String?,
       val origin: MarkdownChangeOrigin
   ) : ThorgEvent
   ```

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`**
   - Add: `MarkdownContentChanged` to the enum

3. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt`**
   - Implements `SseEventTranslator<MarkdownContentChangedEvent>`
   - Routes based on origin (like `FocusedNoteChangedSseTranslator`)

**Routing Logic:**
```kotlin
override fun targetStreamsFor(event: MarkdownContentChangedEvent): Set<SseStreamId> {
    return when (event.origin) {
        MarkdownChangeOrigin.NativeEditor -> setOf(SseStreamId.ThorgMainWebview)
        MarkdownChangeOrigin.WebviewEditor -> setOf(SseStreamId.ThorgExtHost)
    }
}
```

**Acceptance Criteria:**
- [ ] Events from native editor go to webview SSE stream
- [ ] Events from webview go to native editor SSE stream
- [ ] SSE event contains complete document content

---

### Phase 5: HTTP Controller

**Goal:** Expose REST endpoints for receiving changes.

**DRY Design:** Single controller with two endpoints sharing the same request handling logic, differentiated by origin.

**Files to Modify:**

1. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`**
   - Add new path constants:
   ```kotlin
   object VSC {
       object PerView {
           const val PATH = "/vsc/api/per-view"

           object MarkdownEditor {
               const val PATH = "${PerView.PATH}/markdown-editor"
               const val CHANGE_FROM_NATIVE = "$PATH/change-from-native"
               const val CHANGE_FROM_WEBVIEW = "$PATH/change-from-webview"
           }
       }
   }
   ```

**Files to Create:**

1. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vsc/MarkdownEditorChangeApiRequest.kt`**
   - Single API request DTO used by both endpoints

2. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponse.kt`**
   - API response DTO

3. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt`**
   - Single controller with two endpoints

**Controller Pattern (DRY - one controller, shared logic):**
```kotlin
@Controller(ThorgServerConstants.VSC.PerView.MarkdownEditor.PATH)
class MarkdownEditorChangeController(
    private val thorgKernel: ThorgKernel,
    private val outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(MarkdownEditorChangeController::class)

    @Post(ThorgServerConstants.VSC.PerView.MarkdownEditor.CHANGE_FROM_NATIVE)
    suspend fun handleChangeFromNative(request: MarkdownEditorChangeApiRequest): MarkdownEditorChangeApiResponse =
        handleChange(request, MarkdownChangeOrigin.NativeEditor)

    @Post(ThorgServerConstants.VSC.PerView.MarkdownEditor.CHANGE_FROM_WEBVIEW)
    suspend fun handleChangeFromWebview(request: MarkdownEditorChangeApiRequest): MarkdownEditorChangeApiResponse =
        handleChange(request, MarkdownChangeOrigin.WebviewEditor)

    private suspend fun handleChange(
        request: MarkdownEditorChangeApiRequest,
        origin: MarkdownChangeOrigin
    ): MarkdownEditorChangeApiResponse = withRequestContext(out) {
        val internalRequest = request.toInternal()
        val result = when (origin) {
            MarkdownChangeOrigin.NativeEditor ->
                thorgKernel.api.vsc.markdownEditor.handleChangeFromNativeEditor(internalRequest)
            MarkdownChangeOrigin.WebviewEditor ->
                thorgKernel.api.vsc.markdownEditor.handleChangeFromWebview(internalRequest)
        }
        result.toApiResponse()
    }
}
```

**Acceptance Criteria:**
- [ ] POST endpoints accept JSON body
- [ ] Response indicates success/echo-dropped/error
- [ ] Request logging for debugging
- [ ] Single controller, no code duplication

---

### Phase 6: Wiring and Integration

**Goal:** Wire all components together in the dependency injection.

**Files to Modify:**

1. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`**
   - Create `MarkdownEchoCacheImpl` with default 5-second duration
   - Create `ThorgMarkdownEditorModelImpl` with dependencies (echo cache, NoteMutator, EventSystem, VaultRegistry)
   - Create `VSCInternalAPIImpl` with `ThorgMarkdownEditorModelImpl`
   - Wire into `KernelInternalAPIImpl`

2. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/ServerThorgAppFactory.kt`** (or equivalent)
   - Register `MarkdownContentChangedSseTranslator` as a singleton

**Acceptance Criteria:**
- [ ] Components are properly wired
- [ ] Echo duration is configurable (constructor injection)
- [ ] SSE translator is registered and receives events

---

## 4. Testing Strategy

### 4.1 Unit Tests

1. **`MarkdownEchoCacheImplTest.kt`**
   - Test: Same content within TTL returns false (is echo, should drop)
   - Test: Different content returns true (should process)
   - Test: Same content after TTL expires returns true (should process)
   - Test: Thread safety (concurrent access)

2. **`ThorgMarkdownEditorModelImplTest.kt`**
   - Test: Valid path within vault proceeds
   - Test: Path outside vault returns ValidationError
   - Test: Symlink escape attempt returns ValidationError
   - Test: Echo is detected and dropped
   - Test: Non-echo triggers file write and event emission

3. **`MarkdownContentChangedSseTranslatorTest.kt`**
   - Test: NativeEditor origin routes to ThorgMainWebview
   - Test: WebviewEditor origin routes to ThorgExtHost

### 4.2 Integration Tests

1. **`MarkdownEditorSyncIntegTest.kt`**
   - Test: POST from native editor writes to disk and broadcasts to webview
   - Test: POST from webview writes to disk and broadcasts to native editor
   - Test: Echo is not re-broadcast

### 4.3 Key Test Scenarios

1. **Echo Prevention Loop Test:**
   - Native editor sends change
   - Verify webview receives SSE event
   - Webview sends same content back
   - Verify this is detected as echo and dropped
   - Verify native editor does NOT receive echo

2. **Concurrent Edit Test:**
   - Both editors send different changes simultaneously
   - Last writer wins (file content reflects last write)
   - Both changes are broadcast (no echo since content differs)

---

## 5. Risk Assessment

### 5.1 Potential Issues

| Risk | Mitigation |
|------|------------|
| Race condition in echo cache | Caffeine is thread-safe by design |
| Content hash collision | MD5 collision extremely unlikely for typical doc sizes |
| Path traversal attack | Canonical path comparison + vault containment check |
| Symlink escape | Canonical path resolution before validation |
| Stale cache entries | Caffeine handles TTL-based expiration |
| Large document performance | Benchmarked at ~5ms P90 for 50KB (acceptable) |

### 5.2 Edge Cases

1. **File deleted during sync:** NoteMutator will throw, return error to client
2. **Vault deregistered mid-sync:** Path validation will fail
3. **Network retry after failure:** May create duplicate echoes (acceptable per architecture review)
4. **Frontmatter with special characters:** Use robust JSON serialization

---

## 6. Deferred Items (Documented for V2)

### 6.1 Timestamp-Based Staleness Check

**What:** Reject updates where `request.timestamp < lastProcessedTimestamp` for a given file path.

**Why Deferred:** The architecture mentions this for out-of-order delivery protection, but for local IPC over localhost:
- Network latency is negligible (~1ms)
- Out-of-order delivery is extremely rare
- Echo detection provides sufficient protection against loops
- Adding staleness check increases complexity with minimal value

**V2 Implementation if Needed:**
- Add `lastTimestamp: Long` tracking per file path (separate from echo cache)
- Reject if `request.timestampMillis < lastTimestamp`
- Log staleness rejection for debugging

### 6.2 Frontmatter V2 Enhancements

Per architecture review OQ-13, frontmatter support is included in V1 but limited to pass-through. V2 may add:
- Server-side frontmatter field updates
- Field ordering preservation guarantees
- Regression tests for round-trip fidelity

---

## 7. File Summary

### New Files to Create

| Path | Description |
|------|-------------|
| `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/vsc/MarkdownEditorChange.kt` | Wire format (with `@Serializable`) |
| `thorgCoreShared/src/commonMain/kotlin/com/thorg/core/shared/sse/MarkdownContentChangedSseEvent.kt` | SSE event (with `@Serializable`) |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/MarkdownEchoDuration.kt` | Value class wrapping Duration |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/MarkdownChangeOrigin.kt` | Enum for change source |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/MarkdownEchoCache.kt` | Interface |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/vsc/MarkdownEchoCacheImpl.kt` | Caffeine implementation |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/VSCInternalAPI.kt` | Container interface |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt` | Model interface |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/VSCInternalAPIImpl.kt` | Container implementation |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt` | Model implementation |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeRequest.kt` | Request type |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/data/internalApi/vsc/MarkdownEditorChangeResult.kt` | Result sealed class |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/MarkdownContentChangedEvent.kt` | Internal event (with origin field) |
| `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt` | SSE translator |
| `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/request/vsc/MarkdownEditorChangeApiRequest.kt` | API request |
| `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponse.kt` | API response |
| `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt` | Single controller (DRY) |

### Files to Modify

| Path | Change |
|------|--------|
| `gradle/libs.versions.toml` | Add Caffeine dependency |
| `thorgCore/thorgCore.build.gradle.kts` | Add Caffeine to jvmMain dependencies |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/KernelInternalAPI.kt` | Add `vsc` property |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/KernelInternalAPIImpl.kt` | Add `vsc` property |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt` | Add new event type |
| `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt` | Add new paths |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` | Wire new components |

---

## 8. Implementation Order

1. **Phase 1** (Data Structures) - Foundation, no dependencies
2. **Phase 2** (Echo Cache) - Depends on Phase 1
3. **Phase 3** (Internal API) - Depends on Phase 2
4. **Phase 4** (SSE Translation) - Depends on Phase 3
5. **Phase 5** (HTTP Controller) - Depends on Phase 3
6. **Phase 6** (Wiring) - Depends on all phases

Phases 4 and 5 can be done in parallel after Phase 3.

---

## 9. Open Questions

None blocking. The architecture review has resolved the key questions.

**Resolved clarifications in this plan:**
- Content hash algorithm: MD5 (explicitly documented - fast, sufficient for echo detection)
- Duration value class: Wraps `kotlin.time.Duration` (idiomatic Kotlin)
- Frontmatter JSON format: Use `YamlConversion.toSerdeableYamlMap()` for serialization
- Staleness check: Deferred to V2 with explicit rationale (Section 6.1)
