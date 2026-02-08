# Implementation Plan: IndexChangeRequestEvent Feature

## 1. Problem Understanding

### Goal
Implement a way to trigger indexing updates for files that have **NOT changed on disk**. This enables explicit re-indexing or de-indexing requests independent of file system events.

### Key Requirements
1. Create `IndexChangeRequestEvent` - A new Event type that carries index/de-index intent
2. Create `IndexChangeRequestEventListener` - Listens for the new event and routes to staging area
3. Update `FileChangeStagingArea` - New method to accept `StagedEntrySource` directly (DRY refactor)
4. Update `StagedEntrySource` - Add new variant `FromExplicitRequest`
5. Wire up the listener in `Initializer`
6. Add integration tests following `ThorgKernelDescribeSpec` pattern

### Assumptions
- The new event shares the same staging/deduplication mechanism as `FileNotificationEvent`
- The `FileChangeOutstandingEventsCounter` should track these events too (same pipeline)
- No new outstanding events counter is needed (reuse existing infrastructure)

---

## 2. High-Level Architecture

### Data Flow

```
[External caller] 
    │
    ▼ emitEvent(IndexChangeRequestEvent)
[EventSystem]
    │
    ▼ routes to listener based on EventType
[IndexChangeRequestEventListener]
    │
    ▼ wraps in StagedEntrySource.FromExplicitRequest
[FileChangeStagingArea.addSource(source)]
    │
    ▼ same deduplication logic
[FileChangeEventProcessor] (existing, unchanged)
```

### Component Relationships

- `IndexChangeRequestEvent` extends `Event`, similar to `FileNotificationEvent`
- `StagedEntrySource.FromExplicitRequest` implements `StagedEntrySource` sealed interface
- `IndexChangeRequestEventListener` implements `EventListener`, mirrors `FileChangeEventListener`
- `FileChangeStagingArea` gains a new `addSource(StagedEntrySource)` method; existing `add(FileNotificationEvent)` delegates to it

---

## 3. Implementation Phases

### Phase 1: Data Layer (Events and Sources)

**Goal**: Define the new event type and source variant.

**Files to Create/Modify**:

1. **NEW**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt`
   ```kotlin
   @Serializable
   data class IndexChangeRequestEvent(
     @Serializable(with = FilePathAsStringSerializer::class)
     val filePath: FilePath,
     val intent: IndexIntent,
     val extraDebugInfo: String? = null,
   ) : Event(EventType.IndexChangeRequest)
   ```

2. **MODIFY**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`
   - Add new enum entry:
   ```kotlin
   /**
    * Emitted when an explicit index/de-index request is made.
    * Unlike FileNotification, this does not require file changes on disk.
    */
   IndexChangeRequest(IndexChangeRequestEvent::class, isError = false),
   ```

3. **MODIFY**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt`
   - Add new sealed class variant:
   ```kotlin
   /** Entry originated from an explicit index change request (not file watcher). */
   data class FromExplicitRequest(
     val event: IndexChangeRequestEvent,
   ) : StagedEntrySource {
     override val filePath: FilePath get() = event.filePath
     override val sequenceNum: EventSequenceNum get() = event.eventSequenceNum
     override val intent: IndexIntent get() = event.intent
   }
   ```

**Dependencies**: None (foundational)

**Verification**: 
- Code compiles
- Unit tests for new data classes (serialization round-trip if needed)

---

### Phase 2: Staging Area Refactor (DRY)

**Goal**: Extract common staging logic to accept any `StagedEntrySource`.

**Files to Modify**:

1. **MODIFY**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt`

   **Interface changes**:
   ```kotlin
   interface FileChangeStagingArea {
     /** Generic add that works with any StagedEntrySource. */
     suspend fun addSource(source: StagedEntrySource)
     
     /** Convenience method for file watcher events (delegates to addSource). */
     suspend fun add(event: FileNotificationEvent) = 
       addSource(StagedEntrySource.FromFileWatcher(event))
     
     // ... existing methods unchanged
   }
   ```

   **Implementation changes in `FileChangeStagingAreaImplUnsynced`**:
   - Rename existing `add(FileNotificationEvent)` implementation logic to `addSource(StagedEntrySource)`
   - The current code already creates `StagedEntry(source = StagedEntrySource.FromFileWatcher(event))` - just extract the source wrapping outside
   - Key logic (deduplication by path, sequence number comparison) remains identical

**Dependencies**: Phase 1 complete (need `FromExplicitRequest` variant for exhaustive when)

**Verification**:
- Existing tests still pass (no behavior change for `FileNotificationEvent` path)
- New method is available

---

### Phase 3: Event Listener

**Goal**: Create the listener that bridges events to staging area.

**Files to Create**:

1. **NEW**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventListener.kt`
   ```kotlin
   /**
    * Listens for [EventType.IndexChangeRequest] events and routes them to staging area.
    * 
    * Mirrors [FileChangeEventListener] but for explicit index requests.
    */
   @AnchorPoint("anchor_point.IndexChangeRequestEventListener")
   class IndexChangeRequestEventListener(
     outFactory: OutFactory,
     val stagingArea: FileChangeStagingArea,
     val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
   ) : EventListener {
     override val sourceComponentName = "IndexChangeRequestEventListener"
     override val eventTypes: Set<EventType> = setOf(EventType.IndexChangeRequest)

     override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = 
       fileChangeOutstandingEventsCounter.areThereOutstandingEvents()

     override suspend fun awaitZeroOutstandingEventsOutOfHandler() {
       fileChangeOutstandingEventsCounter.awaitZeroOutstandingEvents()
     }

     private val out = outFactory.getOutForClass(IndexChangeRequestEventListener::class)

     override val eventHandler: suspend (rawEvent: Event) -> Unit = { rawEvent ->
       out.debug("about_to_add_index_change_request_to_staging_area") {
         listOf(Val(rawEvent, ValType.EVENT))
       }

       val event = rawEvent as IndexChangeRequestEvent
       stagingArea.addSource(StagedEntrySource.FromExplicitRequest(event))
     }
   }
   ```

**Dependencies**: Phase 1 and Phase 2 complete

**Verification**:
- Code compiles
- Unit test: verify handler calls `stagingArea.addSource` with correct source type

---

### Phase 4: Wiring

**Goal**: Register the new listener in the initialization flow.

**Files to Modify**:

1. **MODIFY**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt`
   - In the same location where `FileChangeEventListener` is registered (around line 404), add:
   ```kotlin
   eventSystem.registerToListenForEvent(
     IndexChangeRequestEventListener(
       stagingArea = internalObjects.stagingArea,
       outFactory = outFactory,
       fileChangeOutstandingEventsCounter = internalObjects.fileChangeOutstandingEventsCounter,
     ),
   )
   ```

**Dependencies**: Phase 3 complete

**Verification**:
- Kernel initializes without errors
- Both listeners are registered

---

### Phase 5: Handle New Source in Downstream Code

**Goal**: Ensure exhaustive `when` expressions handle the new source variant.

**Files to Modify**:

1. **MODIFY**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt`
   - Update `copyWithUpdatedFileRevision()` to handle `FromExplicitRequest`:
   ```kotlin
   fun copyWithUpdatedFileRevision(): StagedEntry {
     return when (val src = source) {
       is StagedEntrySource.FromFileWatcher -> StagedEntry(
         source = StagedEntrySource.FromFileWatcher(src.event.copyForUpdatedFieldRevision())
       )
       is StagedEntrySource.FromExplicitRequest -> {
         // Explicit requests already have explicit intent; create new event with same data
         // This maintains the same semantics for front matter update scenarios
         this // Return unchanged - explicit requests don't need revision updates
       }
     }
   }
   ```
   
   **Design Decision**: For explicit requests, `copyWithUpdatedFileRevision` returns unchanged since:
   - This method is for front matter `updated` field scenarios
   - Explicit requests already have deliberate intent
   - If this assumption is wrong, we can revisit

2. **Search for other `when` on `StagedEntrySource`** and update as needed

**Dependencies**: Phase 1 complete

**Verification**:
- Code compiles with no warnings about non-exhaustive when

---

### Phase 6: Integration Tests

**Goal**: Verify end-to-end behavior.

**Files to Create**:

1. **NEW**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventIntegTest.kt`

**Test Scenarios**:

```kotlin
@OptIn(ExperimentalKotest::class)
class IndexChangeRequestEventIntegTest : ThorgKernelDescribeSpec({

  describe("IndexChangeRequestEvent").config(isIntegTestEnabled()) {
    
    describe("TO_INDEX intent") {
      it("SHOULD index file that exists but was not previously indexed") {
        // GIVEN: File exists on disk, not yet indexed
        // WHEN: Emit IndexChangeRequestEvent with TO_INDEX
        // THEN: File should be indexed
      }
      
      it("SHOULD re-index file that is already indexed") {
        // GIVEN: Note exists and is indexed
        // WHEN: Modify file on disk (without triggering file watcher)
        // WHEN: Emit IndexChangeRequestEvent with TO_INDEX  
        // THEN: Index should reflect new content
      }
    }
    
    describe("TO_DEINDEX intent") {
      it("SHOULD de-index file that is currently indexed") {
        // GIVEN: Note is indexed
        // WHEN: Emit IndexChangeRequestEvent with TO_DEINDEX
        // THEN: Note should no longer be in index
      }
      
      it("SHOULD handle de-index request for non-indexed file gracefully") {
        // GIVEN: File not in index
        // WHEN: Emit IndexChangeRequestEvent with TO_DEINDEX
        // THEN: No error, no-op
      }
    }
    
    describe("deduplication") {
      it("SHOULD deduplicate multiple requests for same file path") {
        // GIVEN: -
        // WHEN: Emit two IndexChangeRequestEvents for same path in quick succession
        // THEN: Only latest (by sequence num) should be processed
      }
    }
  }
  
}, config = ThorgKernelDescribeSpecConfig.forIntegTest())
```

**Dependencies**: All previous phases

**Verification**:
- All tests pass
- `./gradlew jvmTest` passes

---

## 4. Technical Considerations

### Thread Safety
- `FileChangeStagingArea` is already `@ThreadSafe` - the new `addSource` method must maintain this
- The implementation uses `Mutex` internally (via `FileChangeStagingAreaImpl`) - no changes needed

### Outstanding Events Counter
- Reusing `FileChangeOutstandingEventsCounter` for the new event type
- This means `awaitZeroOutstandingEvents` will wait for both file watcher AND explicit request events
- This is the desired behavior (same pipeline)

### Serialization
- `IndexChangeRequestEvent` needs `@Serializable` annotation
- Uses existing `FilePathAsStringSerializer` for `FilePath` field
- `IndexIntent` is already `@Serializable` as an enum

### Error Handling
- Follows same patterns as `FileNotificationEvent` processing
- File not existing during TO_INDEX should be logged but not throw (graceful handling)

---

## 5. Testing Strategy

### Unit Tests
- `IndexChangeRequestEvent` serialization round-trip
- `StagedEntrySource.FromExplicitRequest` property accessors

### Integration Tests (Phase 6)
- End-to-end scenarios as outlined above
- Use `kernel.emitEvent()` to emit events
- Use `kernel.awaitZeroOutstandingEventsWithoutDelay()` to wait for processing
- Use `kernel.asserter` for index state assertions

### Existing Test Verification
- Run full test suite to ensure no regressions
- Pay special attention to tests in `fileChangeProcessor` package

---

## 6. Open Questions / Decisions Needed

### Q1: Should `copyWithUpdatedFileRevision` for explicit requests return unchanged or throw?
**Recommendation**: Return unchanged. Explicit requests have deliberate intent and don't need front matter revision logic.

### Q2: Should there be a separate `OutstandingEventsCounter` for explicit requests?
**Recommendation**: No. Reuse existing counter. Both event types feed the same processing pipeline.

### Q3: Should explicit requests bypass deduplication?
**Recommendation**: No. Same deduplication rules apply - if multiple requests for same path arrive, latest wins.

---

## 7. File Summary

### Files to Create
| Path | Purpose |
|------|---------|
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/IndexChangeRequestEvent.kt` | New event data class |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventListener.kt` | Event listener |
| `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventIntegTest.kt` | Integration tests |

### Files to Modify
| Path | Changes |
|------|---------|
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt` | Add `IndexChangeRequest` enum entry |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt` | Add `FromExplicitRequest` variant |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt` | Add `addSource()` method, refactor `add()` |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt` | Update `copyWithUpdatedFileRevision()` |
| `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt` | Register new listener |

---

## 8. Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Breaking existing `FileNotificationEvent` flow | Phase 2 is a pure refactor; existing tests must pass |
| Missing `when` exhaustiveness | Compiler will catch; search for `when.*StagedEntrySource` |
| Thread safety issues in staging area | Existing mutex pattern; no new concurrency primitives |
| Outstanding events not properly tracked | Reuse existing counter; integration tests will verify |

---

## 9. Implementation Order Summary

1. Phase 1 - Data Layer (Events and Sources)
2. Phase 2 - Staging Area Refactor
3. Phase 5 - Handle New Source in Downstream (can be parallel with Phase 3-4)
4. Phase 3 - Event Listener
5. Phase 4 - Wiring
6. Phase 6 - Integration Tests

Estimated effort: 2-4 hours for an experienced developer familiar with the codebase.
