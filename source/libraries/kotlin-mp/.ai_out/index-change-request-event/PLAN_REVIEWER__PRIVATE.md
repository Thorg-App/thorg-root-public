# Plan Reviewer Private Context

## Files Reviewed

### Plan
- `.ai_out/index-change-request-event/PLANNER__PUBLIC.md` - Full implementation plan

### Codebase Files Examined
1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/EventType.kt` - EventType enum
2. `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/Event.kt` - Base Event class
3. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt` - Sealed interface
4. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt` - Staging area impl
5. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventListener.kt` - Existing listener
6. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt` - Staged entry with `when`
7. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/IndexIntent.kt` - Enum (NOT @Serializable)
8. `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/events/data/FileNotificationEvent.kt` - Reference for event pattern
9. `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt` - Wiring location

## Findings Summary

### Serialization Issue Found
- `IndexIntent.kt` does NOT have `@Serializable` annotation
- Plan assumes it does ("IndexIntent is already @Serializable as an enum")
- This needs to be added for `IndexChangeRequestEvent` to serialize properly

### DRY Refactor Review
- Current `add(FileNotificationEvent)` method in `FileChangeStagingAreaImplUnsynced`:
  - Lines 110-141 contain the deduplication logic
  - Creates `StagedEntry(source = StagedEntrySource.FromFileWatcher(event))` inline
- Plan's approach is correct: extract to `addSource(StagedEntrySource)` with the core logic
- The default method in interface for `add(FileNotificationEvent)` is a clean approach

### Thread Safety
- `FileChangeStagingAreaImpl` uses `Mutex` properly
- New `addSource` will be wrapped in same mutex pattern - verified correct

### Outstanding Events Counter
- Both listeners sharing same counter is correct design - same processing pipeline

### Exhaustive When
- Only one `when` on `StagedEntrySource` found: `copyWithUpdatedFileRevision()` in StagedEntry.kt
- Plan correctly identifies and addresses this

### Test Pattern
- `ThorgKernelDescribeSpec` is the correct base class
- Integration test scenarios cover the key cases
- Missing: Unit test for staging area's `addSource` method directly

## Key Review Points for PUBLIC Document
1. IndexIntent needs @Serializable - this is a blocking issue in the plan's assumptions
2. Consider whether unit tests for StagedEntry.copyWithUpdatedFileRevision behavior are needed
3. The DRY refactor is well-designed but needs implementation detail for synchronized wrapper
