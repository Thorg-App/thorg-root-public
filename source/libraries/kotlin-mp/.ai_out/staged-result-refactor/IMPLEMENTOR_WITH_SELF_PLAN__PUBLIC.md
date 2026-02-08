# Refactoring Complete: ShallowParsedFileChangeEvents to Use StagedEntry

## Summary

Successfully refactored `ShallowParsedFileChangeEvents` and related notification types to hold `StagedEntry` instead of `FileNotificationEvent`. This enables future index intent events to flow through the same pipeline without special-casing.

## Changes Made

### Phase 1: Updated Notification Types
- `ShallowParsedNoteExistsEvent`: Changed `event: FileNotificationEvent` to `stagedEntry: StagedEntry`
- `ShallowParsedFileAbsentNotification`: Changed `event: FileNotificationEvent` to `stagedEntry: StagedEntry`
- `ShallowParsedNonMarkdownNotification`: Changed `event: FileNotificationEvent` to `stagedEntry: StagedEntry`
- `ShallowParsedNonParseableNotification`: Changed `event: FileNotificationEvent` to `stagedEntry: StagedEntry`

### Phase 2: Updated FileChangeEventShallowParser
- Updated all extension functions to pass `StagedEntry` directly instead of extracting `FileNotificationEvent`

### Phase 3: Created StagedEntryProcessedEvent
- Created new `StagedEntryProcessedEvent` class with `processed: StagedEntry`
- Deleted old `FileNotificationProcessedEvent.kt` file
- Moved `ProcessingType` enum to the new file
- Added `@Serializable` annotations to `StagedEntry` and `StagedEntrySource`

### Phase 4: Updated EventType Enum
- Renamed `FileNotificationProcessed` to `StagedEntryProcessed`

### Phase 5: Updated ShallowParsedFileChangeEvents
- Updated `toProcessedEvents()` to create `StagedEntryProcessedEvent` from `stagedEntry`

### Phase 6: Updated FrontMatterUpdatedFieldLogic
- Updated to create new `StagedEntry` with revised event for updated field revisions

### Phase 7: Updated FileChangeEventProcessorL0 and L1
- Updated return types to `List<StagedEntryProcessedEvent>`
- Updated logging to use `stagedEntry` instead of `event`

### Phase 8: Updated Downstream Consumers
- `EnsureNoteIndexedLogic`: Updated to use `StagedEntryProcessedEvent`
- `SingleFileProcessedAwaiter`: Updated event type and references
- All test awaiters in `thorgCoreTestTools`: Updated to use `StagedEntryProcessedEvent`

### Phase 9: Updated Tests
- Created new `StagedEntryProcessedEventTest.kt`
- Deleted old `FileNotificationProcessedEventTest.kt`
- Updated `IndexUpdatedWaiter` to use `EventType.StagedEntryProcessed`
- Updated `FileChangeEventProcessorDuplicateEventProcessingIntegTest` references

## Files Modified

### Main Source Files
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/notification/ShallowParsedNoteExistsEvent.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/notification/ShallowParsedFileAbsentNotification.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/data/ShallowParsedNonMarkdownNotification.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/data/ShallowParsedNonParseableNotification.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventShallowParser.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/StagedEntryProcessedEvent.kt` (NEW)
- `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/EventType.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/data/ShallowParsedFileChangeEvents.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FrontMatterUpdatedFieldLogic.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL0.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL1.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/EnsureNoteIndexedLogic.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/awaiter/SingleFileProcessedAwaiter.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt` (added @Serializable)
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntrySource.kt` (added @Serializable)

### Test Files
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/events/data/StagedEntryProcessedEventTest.kt` (NEW)
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/testutil/IndexUpdatedWaiter.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorDuplicateEventProcessingIntegTest.kt`

### Test Tools
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedAwaiter.kt`
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForFileByContentAwaiter.kt`
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForFileByCountAwaiter.kt`
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForFilesAwaiter.kt`
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForNoteNameByCountAwaiter.kt`
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForNoteNamesAwaiter.kt`

### Deleted Files
- `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/FileNotificationProcessedEvent.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/events/data/FileNotificationProcessedEventTest.kt`

## Test Results

All tests pass:
- Compilation: SUCCESS
- Unit tests: PASS
- Integration tests: PASS

## Decisions Made During Implementation

1. **Removed `filePresence` property**: As per the plan, consumers now use `intent` directly instead of `filePresence`.

2. **Added @Serializable annotations**: `StagedEntry` and `StagedEntrySource` needed `@Serializable` annotations for the compact JSON serialization to work.

3. **Compact serialization includes both filePath and fileNotificationEvent**: The compact serialization now includes both the `filePath` (always available) and the `fileNotificationEvent` (nullable for future index intent sources).

4. **Replaced FilePresence checks with IndexIntent checks**: In `FileChangeProcessedForFileByContentAwaiter`, replaced `event.filePresence == FilePresence.Present` with `event.processed.intent == IndexIntent.TO_INDEX`.

## Reviewer Feedback Addressed

### Iteration 1: Stale Comment References

**Issue**: Several comments still referenced `[[FileNotificationProcessed]]` instead of `[[StagedEntryProcessed]]`.

**Fixed Files**:
- `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/EventType.kt:51` - Updated `FileNotification` event comment
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForFileByCountAwaiter.kt:13` - Updated KDoc
- `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/await/file_change_processed/FileChangeProcessedForFileByContentAwaiter.kt:21` - Updated KDoc

**Verification**: Compilation passes after fix.

## Reviewer Feedback Addressed - Iteration 2

### StagedEntry API Improvements

**Issues addressed**:
1. Logging code used `requireFileNotificationEvent().toVal()` which would break with index intent sources
2. Copy pattern in `FrontMatterUpdatedFieldLogic.kt` was fragile and exposed internal structure

**Solutions implemented**:

1. **Added `toVal()` extension function on `StagedEntry`**:
   - Added `STAGED_ENTRY` to `ValType` enum
   - Created `fun StagedEntry.toVal(description: String? = null): Val`
   - Updated `FileChangeStagingArea.kt` to use `existingEntry.toVal()` instead of `existingEntry.requireFileNotificationEvent().toVal()`

2. **Added `copyWithUpdatedFileRevision()` method on `StagedEntry`**:
   - Encapsulates copy logic within `StagedEntry` class
   - Uses exhaustive `when` on sealed source type for compile-time safety
   - Updated `FrontMatterUpdatedFieldLogic.kt` to use the new method

3. **`requireFileNotificationEvent()` kept for tests**:
   - Remaining usages are in test code for assertion purposes
   - Test code legitimately needs to verify underlying event details
   - Method provides value for transitional periods and follows Kotlin patterns (`firstOrNull()` / `first()`)

**Files Modified**:
- `asgardCore/src/commonMain/kotlin/com/asgard/core/data/value/ValType.kt` - Added `STAGED_ENTRY` enum
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/StagedEntry.kt` - Added `toVal()` and `copyWithUpdatedFileRevision()`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt` - Updated logging to use `StagedEntry.toVal()`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FrontMatterUpdatedFieldLogic.kt` - Updated to use `copyWithUpdatedFileRevision()`

**Verification**: Compilation and all tests pass.

## Convergence Status

**READY FOR CONVERGENCE** - All reviewer feedback has been addressed.

## Future Work

1. Adding `FromIndexIntent` source type (deferred - types are modeled but implementation deferred)
2. Vault registration/deregistration integration (separate PR)
