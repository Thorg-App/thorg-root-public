# Planner Private Context: IndexChangeRequestEvent

## Code References Collected

### Event Pattern (FileNotificationEvent)
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/FileNotificationEvent.kt`
```kotlin
@Serializable
data class FileNotificationEvent(
  @Serializable(with = FilePathAsStringSerializer::class)
  val filePath: FilePath,
  val updateType: FileWatcherEventType,
  val extraDebugInfo: String? = null,
) : Event(EventType.FileNotification)
```

### EventType Enum
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`
- Lines 12-99
- Has `eventPayloadClass` and `isError` parameters
- Add new entry before semicolon

### StagedEntrySource
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt`
```kotlin
sealed interface StagedEntrySource {
  val filePath: FilePath
  val sequenceNum: EventSequenceNum
  val intent: IndexIntent

  data class FromFileWatcher(val event: FileNotificationEvent) : StagedEntrySource { ... }
}
```

### FileChangeStagingArea Implementation
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt`
- Interface at lines 19-58
- `FileChangeStagingAreaImpl` (synchronized wrapper) at lines 62-98
- `FileChangeStagingAreaImplUnsynced` at lines 100-166

Key implementation in `add()`:
```kotlin
override suspend fun add(event: FileNotificationEvent) {
  this.fileChangeOutstandingEventsCounter.eventAddedToStagingArea()
  val absoluteNormalizedPathStr = event.filePath.absoluteNormalizedPathStr
  val existingEntry = stagedPathToEntry[absoluteNormalizedPathStr]
  val newEntry = StagedEntry(source = StagedEntrySource.FromFileWatcher(event))
  // ... deduplication logic
}
```

### FileChangeEventListener
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventListener.kt`
- Lines 13-53
- Has `@AnchorPoint("anchor_point.VRZbiBJSSMdREt0xliKoyrZz")`

### Initializer Registration
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt`
- FileChangeEventListener registered around line 404
- Uses `internalObjects.stagingArea` and `internalObjects.fileChangeOutstandingEventsCounter`

### StagedEntry.copyWithUpdatedFileRevision()
**File**: `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt`
- Lines 31-45
- Uses exhaustive `when` on `StagedEntrySource` - must handle new variant

### Test Pattern
**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/related/FakeFileWatcherIntegTest.kt`
```kotlin
@OptIn(ExperimentalKotest::class)
class FakeFileWatcherIntegTest : ThorgKernelDescribeSpec(
  { ... },
  config = ThorgKernelDescribeSpecConfig.forIntegTest(...)
)
```

Test utilities:
- `kernel.testNoteFactory.createTestNote()`
- `kernel.awaitZeroOutstandingEventsWithoutDelay()`
- `kernel.emitEvent()`
- `kernel.asserter`

## Key Decisions Made

1. **Reuse `FileChangeOutstandingEventsCounter`**: Both event types feed same pipeline
2. **`addSource(StagedEntrySource)` pattern**: DRY refactor, existing `add()` delegates
3. **`copyWithUpdatedFileRevision` for explicit requests**: Returns unchanged (explicit intent)
4. **Same deduplication**: Latest event by sequence number wins

## Imports to Remember

For `IndexChangeRequestEvent`:
```kotlin
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.FilePathAsStringSerializer
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import kotlinx.serialization.Serializable
```

For `IndexChangeRequestEventListener`:
```kotlin
import com.asgard.out.OutFactory
import com.asgard.out.Val
import com.asgard.out.ValType
import com.thorg.core.index.fileChangeProcessor.FileChangeStagingArea
import com.thorg.core.index.fileChangeProcessor.FileChangeOutstandingEventsCounter
import com.thorg.core.index.fileChangeProcessor.data.StagedEntrySource
import com.thorg.core.orchestration.events.Event
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
```
