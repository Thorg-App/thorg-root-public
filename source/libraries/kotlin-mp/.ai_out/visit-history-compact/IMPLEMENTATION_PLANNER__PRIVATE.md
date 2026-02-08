# Implementation Planner Private Context

## Task Summary
Create implementation plan for changing visit history serialization from individual FOCUS/UNFOCUS events to compact VisitPair format.

## Key Files Analyzed

### Core Data Classes
- **VisitPair** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitPair.kt`)
  - Fields: `focusTimestampMillis`, `durationOfVisitMillis`
  - Computed: `unfocusTimestampMillis` = focus + duration
  - Currently: No serialization methods

- **VisitHistoryEvent** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitHistoryEvent.kt`)
  - Current format: `<action>:<timestamp>` (e.g., `F:1234567890`)
  - Has `compactSerialized()` and `uncompactDeserialize()`
  - Uses `DeserializationException` for errors

- **ClosedFocusWindow** (`thorgCore/.../sequenceBasedProcessor/data/Windows.kt`)
  - Represents complete FOCUS+UNFOCUS pair
  - Has: `focusTimestamp`, `unfocusTimestamp`, `sessionDurationMillis`
  - Has: `focusEvent`, `unfocusEvent` (ResolvedPendingVisitEvent)

### Write Path
1. `SingleIterationProcessor.performPass2WritePairs()` - writes events
2. `EnqueuerToVisitWriteChannel.enqueueForWrite(event)` - channel interface
3. `VisitWriteChannel` - `AwaitableChannelImpl<ResolvedPendingVisitEvent>`
4. `VisitHistoryChannelPersister` - consumes channel, calls persistence
5. `VisitHistoryPersistenceLayer.persistEvent()` - orchestrates write
6. `VisitHistoryFile.appendEvent()` - actual file write

### Read Path
1. `VisitHistoryFile.readAllEvents()` - reads and parses all lines
2. `VisitPairUtil.toVisitPairs()` - converts events to pairs

### File Location
- `VisitHistoryFileLocator.getUserVisitDirForVault()` - line 51 has `.resolveDirectory("v")`

## Key Insight
The `ClosedFocusWindow` already has the paired data:
- `focusTimestamp` = when FOCUS started
- `sessionDurationMillis` = UNFOCUS - FOCUS

Currently writes TWO separate events. New approach: write ONE VisitPair.

## Self-Healing Consideration
`readLastEventDuringInitWithSelfHealing()` handles dangling FOCUS (SIGKILL recovery).
With atomic pair writes, there can be no dangling FOCUS. Self-healing becomes unnecessary.

## Complexity Analysis
- Write path changes are more involved (channel type change, persistence layer)
- Read path changes are simpler (just change parsing)
- Directory change is trivial (one line)
- Test updates will be moderate

## Questions for Future Implementation
1. Need to check what calls `LastVisitEventsCache` and whether it can use `VisitPair`
2. Need to verify all consumers of `getAllVisitEventsForUser()` can handle pairs
3. Consider if `VisitHistoryEvent` class should be deprecated/removed
