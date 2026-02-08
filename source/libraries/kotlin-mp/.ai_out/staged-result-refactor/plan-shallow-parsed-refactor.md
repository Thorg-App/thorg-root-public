# Plan: Refactor ShallowParsedFileChangeEvents to Use StagedEntry

## Goal
Refactor `ShallowParsedFileChangeEvents` and related notification types to hold `StagedEntry` instead of `FileNotificationEvent`. This enables future index intent events to flow through the same pipeline without special-casing.

## Problem Statement

Currently, shallow parsed notification types (`ShallowParsedNoteExistsEvent`, `ShallowParsedFileAbsentNotification`, etc.) hold `FileNotificationEvent` directly. This creates a hard dependency on file watcher events and blocks the pipeline from supporting explicit index intent operations.

**Current Flow:**
```
FileNotificationEvent → StagedEntry → ShallowParsed*Notification(event: FileNotificationEvent) → FileNotificationProcessedEvent
```

**Desired Flow:**
```
StagedEntry → ShallowParsed*Notification(stagedEntry: StagedEntry) → StagedEntryProcessedEvent
```

---

## Key Design Decisions

### Decision 1: Notification types hold `StagedEntry`, not `StagedEntrySource`

**Rationale:**
- `StagedEntry` is the standard unit of work throughout the index processing pipeline
- `StagedEntry` provides convenient accessors (`filePath`, `sequenceNum`, `intent`)
- Consistent with existing usage in `StagedResult`, `FileChangeEventShallowParser`, etc.
- `StagedEntrySource` is an internal implementation detail of `StagedEntry`

### Decision 2: Create `StagedEntryProcessedEvent` to replace `FileNotificationProcessedEvent`

**Rationale:**
- The name `FileNotificationProcessedEvent` ties us to file notifications
- New name `StagedEntryProcessedEvent` is source-agnostic
- The processed event should reference what was processed (`StagedEntry`) not just the original source event
- Preserves backward compatibility via `processed.fileNotificationEventOrNull()` for consumers that need the original event

**Alternative Considered:** Keep `FileNotificationProcessedEvent` and add nullable `StagedEntry` field
- Rejected: Creates awkward API with multiple ways to access the same data
- Rejected: Doesn't clearly signal the semantic shift

### Decision 3: `toProcessedEvents()` creates events uniformly from `StagedEntry`

The divergence between file notification and index intent is handled at the **source creation** level (`StagedEntrySource`), not at the **processed event creation** level.

**Implementation:**
- Each `ShallowParsed*Notification` already has a `StagedEntry`
- `toProcessedEvents()` simply wraps each `StagedEntry` with appropriate `ProcessingType`
- No branching needed based on source type

### Decision 4: Downstream consumers access original event via `stagedEntry.fileNotificationEventOrNull()`

For consumers that truly need the `FileNotificationEvent` (e.g., for debugging, logging, or specific file watcher semantics):
- Use `stagedEntry.requireFileNotificationEvent()` if they know it must be a file watcher event
- Use `stagedEntry.fileNotificationEventOrNull()` if they need to handle both sources gracefully

---

## Files to Modify

| File | Change Type | Description |
|------|-------------|-------------|
| `ShallowParsedNoteExistsEvent.kt` | MODIFY | Replace `event: FileNotificationEvent` with `stagedEntry: StagedEntry` |
| `ShallowParsedFileAbsentNotification.kt` | MODIFY | Replace `event: FileNotificationEvent` with `stagedEntry: StagedEntry` |
| `ShallowParsedNonMarkdownNotification.kt` | MODIFY | Replace `event: FileNotificationEvent` with `stagedEntry: StagedEntry` |
| `ShallowParsedNonParseableNotification.kt` | MODIFY | Replace `event: FileNotificationEvent` with `stagedEntry: StagedEntry` |
| `FileNotificationProcessedEvent.kt` | RENAME/MODIFY | Rename to `StagedEntryProcessedEvent`, change `processed: FileNotificationEvent` to `processed: StagedEntry` |
| `ShallowParsedFileChangeEvents.kt` | MODIFY | Update `toProcessedEvents()` to create `StagedEntryProcessedEvent` |
| `FileChangeEventShallowParser.kt` | MODIFY | Pass `StagedEntry` instead of extracting `FileNotificationEvent` |
| `FileChangeEventProcessorL0.kt` | MODIFY | Update return type and logging |
| `FileChangeEventProcessorL1.kt` | MODIFY | Create `StagedEntryProcessedEvent` from `StagedEntry` directly |
| `FrontMatterUpdatedFieldLogic.kt` | MODIFY | Update event copying to preserve `StagedEntry` |
| `EventType.kt` | MODIFY | Rename enum entry `FileNotificationProcessed` to `StagedEntryProcessed` |
| `EnsureNoteIndexedLogic.kt` | MODIFY | Update `mapEventToResult()` to work with `StagedEntryProcessedEvent` |
| `SingleFileProcessedAwaiter.kt` | MODIFY | Update to handle `StagedEntryProcessedEvent` |
| Test files in `thorgCoreTestTools` | MODIFY | Update awaiter classes |
| `FileNotificationProcessedEventTest.kt` | RENAME/MODIFY | Update test class |

---

## Implementation Phases

### Phase 1: Update Notification Types to Hold StagedEntry

**Goal:** Replace `event: FileNotificationEvent` with `stagedEntry: StagedEntry` in all shallow parsed notification types.

**Files:**
1. `ShallowParsedNoteExistsEvent.kt`
2. `ShallowParsedFileAbsentNotification.kt`
3. `ShallowParsedNonMarkdownNotification.kt`
4. `ShallowParsedNonParseableNotification.kt`

**Changes:**
```kotlin
// BEFORE
data class ShallowParsedNoteExistsEvent(
  val event: FileNotificationEvent,
  val note: Note,
)

// AFTER
data class ShallowParsedNoteExistsEvent(
  val stagedEntry: StagedEntry,
  val note: Note,
)
```

**Dependencies:** None

**Verification:** Compile-time errors will guide updates to dependent code

---

### Phase 2: Update FileChangeEventShallowParser

**Goal:** Pass `StagedEntry` directly instead of extracting `FileNotificationEvent`.

**File:** `FileChangeEventShallowParser.kt`

**Changes:**
- Update conversion functions to pass `StagedEntry` instead of calling `requireFileNotificationEvent()`

```kotlin
// BEFORE
private fun ShallowParsedResult<StagedEntry>.toNonParseableNotification(): ShallowParsedNonParseableNotification =
  ShallowParsedNonParseableNotification(
    event = this.metadata.requireFileNotificationEvent(),
  )

// AFTER
private fun ShallowParsedResult<StagedEntry>.toNonParseableNotification(): ShallowParsedNonParseableNotification =
  ShallowParsedNonParseableNotification(
    stagedEntry = this.metadata,
  )
```

**Dependencies:** Phase 1

**Verification:** Compile

---

### Phase 3: Rename and Refactor FileNotificationProcessedEvent

**Goal:** Create source-agnostic processed event type.

**File:** `FileNotificationProcessedEvent.kt` → `StagedEntryProcessedEvent.kt`

**Changes:**
1. Rename class `FileNotificationProcessedEvent` → `StagedEntryProcessedEvent`
2. Change `processed: FileNotificationEvent` → `processed: StagedEntry`
3. Update `filePresence` to use `processed.intent` (or remove if not needed)
4. Update compact serialization to handle both source types

```kotlin
// AFTER
@Serializable
class StagedEntryProcessedEvent(
  /** StagedEntry that was processed. */
  val processed: StagedEntry,
  val note: Note? = null,
  val processingType: ProcessingType,
) : Event(EventType.StagedEntryProcessed), AsgardCompactSerializable {

  /** Returns file presence based on intent. */
  val filePresence: FilePresence
    get() = when (processed.intent) {
      IndexIntent.TO_INDEX -> FilePresence.Present
      IndexIntent.TO_DEINDEX -> FilePresence.NotPresent
    }

  override fun toCompactJson(): String = ...
}
```

**Serialization Consideration:**
The compact serialization currently embeds `FileNotificationEvent`. For index intent entries, we need to handle the absence of this event gracefully.

```kotlin
@Serializable
private data class CompactStagedEntryProcessedEvent(
  // File path is always available
  val filePath: String,
  // Original file notification event (null for index intent sources)
  val fileNotificationEvent: FileNotificationEvent?,
  val noteId: String?,
  val processingType: ProcessingType,
  val intent: IndexIntent,
) : AsgardSerializable { ... }
```

**Dependencies:** Phase 1, Phase 2

**Verification:** Compile, existing tests should guide updates

---

### Phase 4: Update EventType Enum

**File:** `EventType.kt`

**Changes:**
```kotlin
// BEFORE
FileNotificationProcessed(FileNotificationProcessedEvent::class, isError = false),

// AFTER
StagedEntryProcessed(StagedEntryProcessedEvent::class, isError = false),
```

**Dependencies:** Phase 3

---

### Phase 5: Update ShallowParsedFileChangeEvents.toProcessedEvents()

**File:** `ShallowParsedFileChangeEvents.kt`

**Changes:**
```kotlin
// BEFORE
fun toProcessedEvents(): List<FileNotificationProcessedEvent> {
  val existProcessed = shallowParseableNotes.map {
    FileNotificationProcessedEvent(
      it.event,
      it.note,
      processingType = ProcessingType.PROCESSED,
    )
  }
  ...
}

// AFTER
fun toProcessedEvents(): List<StagedEntryProcessedEvent> {
  val existProcessed = shallowParseableNotes.map {
    StagedEntryProcessedEvent(
      processed = it.stagedEntry,
      note = it.note,
      processingType = ProcessingType.PROCESSED,
    )
  }
  ...
}
```

**Dependencies:** Phase 3

---

### Phase 6: Update FrontMatterUpdatedFieldLogic

**File:** `FrontMatterUpdatedFieldLogic.kt`

**Current Behavior:**
- Creates a new `FileNotificationEvent` via `copyForUpdatedFieldRevision()`
- This represents a synthetic event for the updated file

**New Behavior:**
- Need to create a new `StagedEntry` that wraps the revised event
- The source should still be `FromFileWatcher` but with the revised event

**Changes:**
```kotlin
// BEFORE
ShallowParsedNoteExistsEvent(
  event = it.event.copyForUpdatedFieldRevision(),
  note = updatedNote
)

// AFTER
ShallowParsedNoteExistsEvent(
  stagedEntry = StagedEntry(
    source = StagedEntrySource.FromFileWatcher(
      it.stagedEntry.requireFileNotificationEvent().copyForUpdatedFieldRevision()
    )
  ),
  note = updatedNote
)
```

**Note:** This preserves the semantics that the updated file is still a file watcher event, just with revised metadata.

**Dependencies:** Phase 1

---

### Phase 7: Update FileChangeEventProcessorL0 and L1

**Files:**
- `FileChangeEventProcessorL0.kt`
- `FileChangeEventProcessorL1.kt`

**Changes:**
- Update return types from `List<FileNotificationProcessedEvent>` to `List<StagedEntryProcessedEvent>`
- Update `sendEventThatWeIgnored()` to create `StagedEntryProcessedEvent` directly

```kotlin
// FileChangeEventProcessorL1.kt - BEFORE
private suspend fun sendEventThatWeIgnored(toIgnoreDueToBeingOutOfVault: StagedResult) {
  val toSendEvents = toIgnoreDueToBeingOutOfVault.all().map { stagedEntry ->
    FileNotificationProcessedEvent(
      processed = stagedEntry.requireFileNotificationEvent(),
      processingType = ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT,
    )
  }
  ...
}

// AFTER
private suspend fun sendEventThatWeIgnored(toIgnoreDueToBeingOutOfVault: StagedResult) {
  val toSendEvents = toIgnoreDueToBeingOutOfVault.all().map { stagedEntry ->
    StagedEntryProcessedEvent(
      processed = stagedEntry,
      processingType = ProcessingType.NO_OP_DEEMED_AS_NOT_IN_A_VAULT,
    )
  }
  ...
}
```

**Dependencies:** Phase 3

---

### Phase 8: Update Downstream Consumers

**Files:**
- `EnsureNoteIndexedLogic.kt`
- `SingleFileProcessedAwaiter.kt`
- `FileChangeProcessedAwaiter.kt`
- `FileChangeProcessedForFileByContentAwaiter.kt`
- `FileChangeProcessedForFileByCountAwaiter.kt`
- `FileChangeProcessedForFilesAwaiter.kt`
- `FileChangeProcessedForNoteNameByCountAwaiter.kt`
- `FileChangeProcessedForNoteNamesAwaiter.kt`

**Changes:**
- Update type references from `FileNotificationProcessedEvent` to `StagedEntryProcessedEvent`
- Update field access from `event.processed.filePath` to `event.processed.filePath` (unchanged due to `StagedEntry` accessor)
- Update any code that accesses `FileNotificationEvent`-specific fields

**EnsureNoteIndexedLogic.mapEventToResult():**
```kotlin
// BEFORE
private fun mapEventToResult(event: FileNotificationProcessedEvent): FileIndexingResult {
  val filePath = event.processed.filePath
  ...
}

// AFTER
private fun mapEventToResult(event: StagedEntryProcessedEvent): FileIndexingResult {
  val filePath = event.processed.filePath  // Still works - StagedEntry has filePath accessor
  ...
}
```

**Dependencies:** Phase 3

---

### Phase 9: Update Tests

**Files:**
- `FileNotificationProcessedEventTest.kt` → `StagedEntryProcessedEventTest.kt`
- `FileChangeEventProcessorDuplicateEventProcessingIntegTest.kt`
- Any other tests using `FileNotificationProcessedEvent`

**Changes:**
- Rename test files
- Update test data creation to use `StagedEntry` instead of `FileNotificationEvent`
- Add tests for both `FromFileWatcher` and future `FromIndexIntent` sources

**Dependencies:** All previous phases

---

## Technical Considerations

### Serialization

The `CompactFileChangeProcessedEvent` currently serializes `FileNotificationEvent`. For `FromIndexIntent` sources, we need an alternative representation:

```kotlin
@Serializable
private data class CompactStagedEntryProcessedEvent(
  val filePath: String,
  val fileNotificationEvent: FileNotificationEvent?, // null for index intent sources
  val indexIntentReason: IndexIntentReason?,         // null for file watcher sources
  val noteId: String?,
  val processingType: ProcessingType,
  val intent: IndexIntent,
) : AsgardSerializable
```

### Error Handling

The `requireFileNotificationEvent()` calls in current code will throw if called on `FromIndexIntent` sources. Update these to:
1. Use `fileNotificationEventOrNull()` where the event is optional
2. Keep `requireFileNotificationEvent()` only where file watcher source is guaranteed

### Backward Compatibility

Event serialization format changes may affect:
- Log analysis tools
- Event replay functionality

Consider maintaining backward-compatible serialization or versioning the format.

---

## Testing Strategy

### Unit Tests
1. Test `StagedEntryProcessedEvent` creation from `StagedEntry` with `FromFileWatcher` source
2. Test `StagedEntryProcessedEvent` creation from `StagedEntry` with `FromIndexIntent` source (future-proofing)
3. Test serialization/deserialization of both source types
4. Test `toProcessedEvents()` produces correct `ProcessingType` for each notification type

### Integration Tests
1. Verify end-to-end flow: file change → staging → shallow parse → processed event
2. Verify awaiter classes correctly handle new event type
3. Verify `EnsureNoteIndexedLogic` correctly maps results

### Regression Tests
- Existing tests should pass after refactoring (with type updates)
- `FileChangeEventProcessorDuplicateEventProcessingIntegTest` validates deduplication still works

---

## Verification Commands

```bash
# Step 1: Compile
./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm

# Step 2: Run unit tests
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.orchestration.events.data.StagedEntryProcessedEventTest"

# Step 3: Run integration tests
export ASGARD_RUN_INTEG_TESTS=true
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.fileChangeProcessor.FileChangeEventProcessorDuplicateEventProcessingIntegTest"

# Step 4: Full module test
eai2_capture_out ./gradlew thorgCore:jvmTest
```

---

## Decisions Made

1. **Naming:** `StagedEntryProcessedEvent` - confirmed as appropriate name

2. **FilePresence:** **REMOVE** - consumers will use `intent` directly. The `filePresence` property is not actively used.

3. **Serialization:** **Clean break** - no backward compatibility needed

---

## Out of Scope (Future Work)

1. **Adding `FromIndexIntent` source type** - Types are modeled, but implementation deferred
2. **Vault registration/deregistration integration** - Separate PR
3. **Event replay with new format** - May require separate migration work
