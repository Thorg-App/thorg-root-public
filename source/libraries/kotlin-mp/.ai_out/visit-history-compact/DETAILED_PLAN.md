# Visit History Compact Format Implementation Plan

## Summary

Change the visit history serialization from storing individual FOCUS/UNFOCUS events (format: `F:<timestamp>` / `U:<timestamp>`) to storing complete VisitPair records in compact format (`<focusTimestampMillis>:<durationOfVisitMillis>`). This simplifies the persistence layer by directly storing the paired data that already exists in `ClosedFocusWindow` at write time. The directory changes from `v` to `vh` to avoid conflicts with existing data.

## Approach

**Chosen Approach:** Modify the serialization format at the `VisitPair` level and update the write/read paths to work with `VisitPair` instead of individual `VisitHistoryEvent` objects.

**Key Simplification:** The `ClosedFocusWindow` already contains paired FOCUS+UNFOCUS data (`focusTimestamp` + `sessionDurationMillis`). We simply need to serialize this directly as a `VisitPair` rather than writing two separate events.

**Alternatives Considered:**
1. Keep `VisitHistoryEvent` but add a duration field - Rejected: would require parsing both formats
2. Create a new `VisitPairEvent` class separate from `VisitPair` - Rejected: unnecessary complexity; `VisitPair` is already the right abstraction

## Implementation Steps

### Phase 1: Add Serialization to VisitPair (Foundation)

**Step 1.1: Add `compactSerialized()` to VisitPair**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitPair.kt`

Add method:
```kotlin
fun compactSerialized(): String = "$focusTimestampMillis:$durationOfVisitMillis"
```

**Step 1.2: Add `uncompactDeserialize()` companion object method**

Same file. Add:
```kotlin
companion object {
  fun uncompactDeserialize(compactedString: String): VisitPair {
    // Similar error handling pattern to VisitHistoryEvent.uncompactDeserialize
    // Parse "<focusTimestampMillis>:<durationOfVisitMillis>"
    // Throw DeserializationException on invalid format
  }
}
```

Validation rules:
- Must have exactly one colon
- Both parts must be non-empty
- Both parts must be valid non-negative Long values
- Duration cannot be negative

**Step 1.3: Add unit tests for VisitPair serialization**

File: Create `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/data/VisitPairSerializationTest.kt`

Test cases:
- Round-trip serialization (serialize then deserialize)
- Valid formats parse correctly
- Empty string throws DeserializationException
- Missing colon throws DeserializationException
- Empty parts throw DeserializationException
- Non-numeric values throw DeserializationException
- Negative timestamp throws DeserializationException
- Negative duration throws DeserializationException

### Phase 2: Add ClosedFocusWindow to VisitPair Conversion

**Step 2.1: Add `toVisitPair()` method to ClosedFocusWindow**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/data/Windows.kt`

Add method:
```kotlin
fun toVisitPair(): VisitPair = VisitPair(
  focusTimestampMillis = focusTimestamp,
  durationOfVisitMillis = sessionDurationMillis,
)
```

This is straightforward since `ClosedFocusWindow` already has `focusTimestamp` and `sessionDurationMillis`.

### Phase 3: Modify VisitHistoryFile for VisitPair Support

**Step 3.1: Add `appendVisitPair()` method**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryFile.kt`

New method signature:
```kotlin
suspend fun appendVisitPair(newVisitPair: VisitPair)
```

Implementation:
- Read last pair from file (if exists)
- Validate: new pair's focus timestamp must be >= last pair's unfocus timestamp (no overlap)
- Append serialized pair with trailing newline

**Step 3.2: Add `readLastVisitPairIfExists()` method**

Same file. Similar to `readLastEventIfExists()` but returns `VisitPair?`.

**Step 3.3: Add `readLastVisitPair()` method**

Same file. Throws if file doesn't exist or is empty.

**Step 3.4: Add `readAllVisitPairs()` method**

Same file. Returns `List<VisitPair>`.

**Step 3.5: Update validation logic**

The validation in `appendVisitPair` needs to check:
- No overlap: `newPair.focusTimestampMillis >= lastPair.unfocusTimestampMillis`

### Phase 4: Update Write Path

**Step 4.1: Create new channel type for VisitPair**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitWriteChannel.kt`

Option A: Modify existing channel to carry `VisitPair` instead of `ResolvedPendingVisitEvent`
Option B: Create a parallel channel for `VisitPair`

**Recommendation:** Option A is cleaner - change the channel type.

New interface:
```kotlin
interface EnqueuerToVisitWriteChannel {
  suspend fun enqueueForWrite(visitPair: VisitPair, noteId: NoteId)
}
```

Note: We need `noteId` to determine which file to write to.

**Step 4.2: Create data class for write payload**

File: Same as above or new file.

```kotlin
data class VisitPairWriteRequest(
  val visitPair: VisitPair,
  val noteId: NoteId,
)
```

**Step 4.3: Update VisitWriteChannel**

Change from `AwaitableChannelImpl<ResolvedPendingVisitEvent>` to `AwaitableChannelImpl<VisitPairWriteRequest>`.

**Step 4.4: Update SingleIterationProcessor.performPass2WritePairs()**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/SingleIterationProcessor.kt`

Change from:
```kotlin
this.writeEventsChannel.enqueueForWrite(closedWindow.focusEvent)
this.writeEventsChannel.enqueueForWrite(closedWindow.unfocusEvent)
```

To:
```kotlin
this.writeEventsChannel.enqueueForWrite(
  VisitPairWriteRequest(
    visitPair = closedWindow.toVisitPair(),
    noteId = closedWindow.noteId,
  )
)
```

**Step 4.5: Update VisitHistoryPersistenceLayer**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryPersistenceLayer.kt`

Change `persistEvent()` to `persistVisitPair()`:
```kotlin
suspend fun persistVisitPair(visitPairWriteRequest: VisitPairWriteRequest)
```

Implementation calls `visitFile.appendVisitPair(visitPairWriteRequest.visitPair)`.

**Step 4.6: Update VisitHistoryChannelPersister**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryChannelPersister.kt`

Update to consume `VisitPairWriteRequest` and call `persistVisitPair()`.

**Step 4.7: Update LastVisitEventsCache**

The cache currently stores `VisitHistoryEvent`. It needs to be updated to work with `VisitPair` or store the unfocus event derived from the pair.

Option: Change cache to store `VisitPair` and derive `VisitHistoryEvent` on read if needed.

### Phase 5: Update Read Path

**Step 5.1: Update VisitHistoryFile.readAllVisitPairs()**

Already covered in Phase 3.

**Step 5.2: Update VisitEventsBundle**

File: Need to check where this is defined and update it.

The bundle currently holds `Map<NoteId, List<VisitHistoryEvent>>`.
Change to `Map<NoteId, List<VisitPair>>`.

**Step 5.3: Update getAllVisitEventsForUser()**

In `VisitHistoryPersistenceLayer`, update to return pairs directly.

**Step 5.4: Remove/Update VisitPairUtil.toVisitPairs()**

This function converts `List<VisitHistoryEvent>` to `List<VisitPair>`.
- With new format, this conversion is no longer needed for new data.
- Keep for backward compatibility? **No** - per requirements, migration is out of scope.

### Phase 6: Change Directory from `v` to `vh`

**Step 6.1: Update VisitHistoryFileLocator.getUserVisitDirForVault()**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryFileLocator.kt`

Line 51: Change `.resolveDirectory("v")` to `.resolveDirectory("vh")`

### Phase 7: Handle Self-Healing Logic

**Step 7.1: Remove or update `readLastEventDuringInitWithSelfHealing()`**

File: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryFile.kt`

The self-healing logic handles dangling FOCUS events (SIGKILL recovery). With the new format:
- We write complete pairs atomically
- There can be no dangling FOCUS because FOCUS is only written WITH its UNFOCUS
- Self-healing is no longer needed

**Action:** Remove self-healing logic or simplify it. The file will only contain complete pairs.

### Phase 8: Update Tests

**Step 8.1: Update VisitHistoryFileIntegTest**

File: `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryFile/VisitHistoryFileIntegTest.kt`

Update tests to use `appendVisitPair()` and `readAllVisitPairs()`.

**Step 8.2: Update or remove VisitPairUtilTest**

File: `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/data/VisitPairUtilTest.kt`

The `toVisitPairs()` function may no longer be needed. Remove tests or keep for any backward compatibility code.

**Step 8.3: Remove VisitHistoryFile_SelfHealingTest**

File: `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryService/close/VisitHistoryFile_SelfHealingTest.kt`

Self-healing is no longer applicable with atomic pair writes.

**Step 8.4: Update integration tests**

Any integration tests that rely on the FOCUS/UNFOCUS event format need updating.

## Dependencies and Sequencing

```
Phase 1 (VisitPair serialization)
    |
    v
Phase 2 (ClosedFocusWindow.toVisitPair)
    |
    v
Phase 3 (VisitHistoryFile VisitPair methods)
    |
    +------------------------+
    |                        |
    v                        v
Phase 4 (Write path)    Phase 5 (Read path)
    |                        |
    +------------------------+
    |
    v
Phase 6 (Directory change)
    |
    v
Phase 7 (Remove self-healing)
    |
    v
Phase 8 (Update tests)
```

**Parallelizable:**
- Phase 4 and Phase 5 can be done in parallel after Phase 3
- Within Phase 4, steps 4.1-4.3 must come before 4.4-4.7

## Testing Strategy

### Unit Tests

1. **VisitPairSerializationTest** (new)
   - Serialization round-trip
   - Error handling for malformed input
   - Edge cases (zero duration, max values)

2. **ClosedFocusWindowTest** (update)
   - Test `toVisitPair()` conversion

### Integration Tests

1. **VisitHistoryFileIntegTest** (update)
   - `appendVisitPair` appends correctly
   - `readAllVisitPairs` reads correctly
   - Validation prevents overlapping pairs
   - File format is correct (`<focus>:<duration>\n`)

2. **End-to-end test**
   - FOCUS then UNFOCUS results in correct file content
   - Multiple visits are recorded correctly

### Removed Tests

- **VisitHistoryFile_SelfHealingTest** - Self-healing no longer needed

## Documentation Updates

1. Update Thorg note referenced in code: `[Visit history file Content Format](thorg://notes/gos36f970ejrun6glze9asj)`
   - **OUT OF SCOPE** per requirements

2. Update code comments referencing the format
   - In `VisitHistoryFile` KDoc
   - In `VisitPair` KDoc

## Open Questions

1. **Cache format:** Should `LastVisitEventsCache` store `VisitPair` or continue storing `VisitHistoryEvent`?
   - **Recommendation:** Store `VisitPair` and derive event if needed

2. **API compatibility:** Does `getAllVisitEventsForUser()` need to return events or can it return pairs?
   - Need to check all callers
   - **Recommendation:** Change to return pairs; update callers

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Existing data in `v` directory not readable | Old visit history lost | Out of scope per requirements; new directory `vh` avoids conflicts |
| Race condition during write | Data corruption | Existing mutex protection in `VisitHistoryServiceImpl` handles this |
| Partial write (crash during append) | Malformed file | Same risk as before; can add defensive parsing to skip malformed lines |
| Large timestamp overflow | Incorrect data | Long type supports timestamps until year 292 million; not a concern |

## Edge Cases

1. **Zero-duration visit**: Valid case, duration = 0, format: `<timestamp>:0`
2. **Very long visit**: Duration can be very large; Long type handles this
3. **Concurrent reads during write**: Handled by existing synchronization
4. **Empty file**: `readAllVisitPairs()` returns empty list; `readLastVisitPairIfExists()` returns null
5. **File with only whitespace/empty lines**: Filter out empty lines during read

## File Summary

### Modified Files
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitPair.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryFile.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryFileLocator.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitWriteChannel.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryPersistenceLayer.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/persistence/VisitHistoryChannelPersister.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/SingleIterationProcessor.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/resolved/impl/sequenceBasedProcessor/data/Windows.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/VisitHistoryServiceImpl.kt` (minor - cache type)
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryFile/VisitHistoryFileIntegTest.kt`

### New Files
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/data/VisitPairSerializationTest.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitPairWriteRequest.kt` (or add to existing file)

### Potentially Removed Files/Code
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryService/close/VisitHistoryFile_SelfHealingTest.kt`
- Self-healing logic in `VisitHistoryFile.readLastEventDuringInitWithSelfHealing()`
- Possibly `VisitPairUtil.toVisitPairs()` (keep if any backward compat needed)
