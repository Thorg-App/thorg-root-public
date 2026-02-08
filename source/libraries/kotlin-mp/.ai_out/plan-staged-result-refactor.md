# Plan: Refactor StagedResult to Use Index Intent Semantics

## Goal
Refactor `StagedResult` and `FileChangeStagingArea` to use index-intent terminology (`toIndex`/`toDeindex`) instead of file-state terminology (`addedOrModified`/`deleted`). This prepares the API for future explicit index intent operations (vault registration/deregistration) without implementing that feature yet.

## Key Design Decisions

1. **New types**: `IndexIntent` enum, `StagedEntrySource` sealed interface, and `StagedEntry` data class
2. **Rename fields**: `deleted` → `toDeindex`, `addedOrModified` → `toIndex`
3. **Internal storage**: Change from `Map<String, FileNotificationEvent>` to `Map<String, StagedEntry>`
4. **Preserve existing behavior**: File watcher events still work the same way
5. **Model source events explicitly**: Use sealed `StagedEntrySource` to represent both file watcher events and future index intent events (no nullable fields)
6. **Out of scope**: `ShallowParsedFileChangeEvents.deleted` (downstream type, uses "absent" semantics which is valid)

---

## Files to Modify

| File | Change |
|------|--------|
| `thorgCore/.../data/StagedResult.kt` | Rename fields |
| `thorgCore/.../data/IndexIntent.kt` | **NEW FILE** - enum |
| `thorgCore/.../data/StagedEntrySource.kt` | **NEW FILE** - sealed interface for event sources |
| `thorgCore/.../data/StagedEntry.kt` | **NEW FILE** - data class |
| `thorgCore/.../FileChangeStagingArea.kt` | Change internal storage |
| `thorgCore/.../ProcessingDecider.kt` | Update field access |
| `thorgCore/.../FileChangeEventShallowParser.kt` | Update field access |
| `thorgCore/.../FileChangeEventProcessorL0.kt` | Update parameter naming |
| `thorgCore/.../FileChangeEventProcessorL1.kt` | Update field access |
| `thorgCore/.../BackgroundFileChangeProcessorCoroutine.kt` | No changes (uses `.size()` only) |
| `thorgCore/.../FileChangeStagingAreaTest.kt` | Update assertions |

---

## Implementation Steps

### Step 1: Create New Types

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/IndexIntent.kt`
```kotlin
package com.thorg.core.index.fileChangeProcessor.data

/** Represents the intended index operation for a file. */
enum class IndexIntent {
  /** File should be added to or updated in the index. */
  TO_INDEX,

  /** File should be removed from the index. */
  TO_DEINDEX,
}
```

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt`
```kotlin
package com.thorg.core.index.fileChangeProcessor.data

import com.asgard.core.file.FilePath
import com.thorg.core.orchestration.events.data.EventSequenceNum
import com.thorg.core.orchestration.events.data.FileNotificationEvent

/**
 * Source of a staged entry - either from file watcher or explicit index intent.
 *
 * This sealed interface allows us to model both event sources explicitly,
 * avoiding nullable fields and enabling exhaustive when expressions.
 */
sealed interface StagedEntrySource {
  val filePath: FilePath
  val sequenceNum: EventSequenceNum
  val intent: IndexIntent

  /** Entry originated from a file system watcher event. */
  data class FromFileWatcher(
    val event: FileNotificationEvent,
  ) : StagedEntrySource {
    override val filePath: FilePath get() = event.filePath
    override val sequenceNum: EventSequenceNum get() = event.eventSequenceNum
    override val intent: IndexIntent
      get() = if (event.isFilePresent()) IndexIntent.TO_INDEX else IndexIntent.TO_DEINDEX
  }

  /** Entry originated from an explicit index intent (e.g., vault registration/deregistration). */
  data class FromIndexIntent(
    override val filePath: FilePath,
    override val sequenceNum: EventSequenceNum,
    override val intent: IndexIntent,
    val reason: IndexIntentReason,
  ) : StagedEntrySource
}

/** Reason for an explicit index intent operation. */
enum class IndexIntentReason {
  /** Vault was registered, notes should be indexed. */
  VAULT_REGISTERED,

  /** Vault was deregistered, notes should be deindexed. */
  VAULT_DEREGISTERED,
}
```

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt`
```kotlin
package com.thorg.core.index.fileChangeProcessor.data

import com.asgard.core.file.FilePath
import com.thorg.core.orchestration.events.data.EventSequenceNum
import com.thorg.core.orchestration.events.data.FileNotificationEvent

/**
 * Represents a staged entry awaiting index processing.
 *
 * Wraps a [StagedEntrySource] and provides convenient accessors.
 */
data class StagedEntry(
  val source: StagedEntrySource,
) {
  val filePath: FilePath get() = source.filePath
  val sequenceNum: EventSequenceNum get() = source.sequenceNum
  val intent: IndexIntent get() = source.intent

  /** Returns the file notification event if source is [StagedEntrySource.FromFileWatcher]. */
  fun fileNotificationEventOrNull(): FileNotificationEvent? =
    (source as? StagedEntrySource.FromFileWatcher)?.event

  /** Returns the file notification event, throwing if source is not [StagedEntrySource.FromFileWatcher]. */
  fun requireFileNotificationEvent(): FileNotificationEvent =
    fileNotificationEventOrNull()
      ?: error("StagedEntry source is not FromFileWatcher: $source")
}
```

### Step 2: Update StagedResult

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedResult.kt`

Rename:
- `deleted` → `toDeindex`
- `addedOrModified` → `toIndex`

Update all internal usages (`.size`, `.isEmpty()`, `.all()`, `SplitResult`).

```kotlin
data class StagedResult(
  val toDeindex: List<StagedEntry>,
  val toIndex: List<StagedEntry>,
) {
  val size: Int get() = toDeindex.size + toIndex.size

  fun isEmpty() = toDeindex.isEmpty() && toIndex.isEmpty()

  fun size(): Long = toDeindex.size.toLong() + toIndex.size.toLong()

  fun all(): List<StagedEntry> = toDeindex + toIndex

  data class SplitResult(
    val toProcess: StagedResult,
    val toIgnoreDueToBeingOutOfVault: StagedResult,
  )
}
```

### Step 3: Update FileChangeStagingArea Interface

**File**: `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt`

1. Change internal storage from `MutableMap<String, FileNotificationEvent>` to `MutableMap<String, StagedEntry>`
2. Update `add(event)` to convert `FileNotificationEvent` → `StagedEntry`
3. Update `flush()` to partition by `intent` instead of `isFilePresent`
4. Update `toMap()` return type to `Map<String, StagedEntry>`

### Step 4: Update Consumers

#### ProcessingDecider.kt
```kotlin
suspend fun splitByWhetherWeWillProcessOrNot(result: StagedResult): StagedResult.SplitResult {
  val (toProcessIndex, toIgnoreIndex) =
    result.toIndex.partition { shouldProcess(it.filePath) }

  val (toProcessDeindex, toIgnoreDeindex) =
    result.toDeindex.partition { shouldProcess(it.filePath) }

  return StagedResult.SplitResult(
    toProcess = StagedResult(
      toDeindex = toProcessDeindex,
      toIndex = toProcessIndex,
    ),
    toIgnoreDueToBeingOutOfVault = StagedResult(
      toDeindex = toIgnoreDeindex,
      toIndex = toIgnoreIndex,
    ),
  )
}
```

#### FileChangeEventShallowParser.kt
Update `shallowParse()` to use:
- `result.toIndex` instead of `result.addedOrModified`
- `result.toDeindex` instead of `result.deleted`
- Extract `FileNotificationEvent` from `StagedEntry.requireFileNotificationEvent()`

#### FileChangeEventProcessorL1.kt
Update `sendEventThatWeIgnored()` to work with `List<StagedEntry>` and extract events.

### Step 5: Update Tests

**File**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingAreaTest.kt`

- Update assertions from `.deleted`/`.addedOrModified` to `.toDeindex`/`.toIndex`
- Update helper function `assertEmpty()` to use new field names
- Verify that entries are `StagedEntry` with correct `intent` values

---

## Verification

1. **Build**: `./gradlew thorgCore:compileKotlinJvm thorgCore:compileTestKotlinJvm`
2. **Tests**: `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.fileChangeProcessor.FileChangeStagingAreaTest"`
3. **Full module tests**: `eai2_capture_out ./gradlew thorgCore:jvmTest`

---

## Out of Scope (Future Work)

1. **Adding `addIndexIntent()` method to FileChangeStagingArea** - Types are modeled, but method to add them will be added in a follow-up PR
2. **Renaming `ShallowParsedFileChangeEvents.deleted`** - Uses "absent" semantics, valid as-is
3. **Vault registration/deregistration integration** - Separate PR after this groundwork
