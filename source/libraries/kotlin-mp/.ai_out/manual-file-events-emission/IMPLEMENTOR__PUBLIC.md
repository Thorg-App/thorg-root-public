# Implementation Summary: ManualFileChangesEventEmitter emits IndexChangeRequestEvent

## Changes Made

### File Modified
`/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/ManualFileChangesEventEmitter.kt`

### Summary
Changed `ManualFileChangesEventEmitter` to emit `IndexChangeRequestEvent` instead of `FileNotificationEvent`.

### Key Changes
1. **Updated imports**:
   - Removed: `FileWatcherEventType`, `FileNotificationEvent`
   - Added: `IndexIntent`, `IndexChangeRequestEvent`

2. **Method implementations**:
   - `emitFilesCreated`: Now emits `IndexChangeRequestEvent` with `IndexIntent.TO_INDEX`
   - `emitFilesModified`: Now emits `IndexChangeRequestEvent` with `IndexIntent.TO_INDEX`
   - `emitFilesDeleted`: Now emits `IndexChangeRequestEvent` with `IndexIntent.TO_DEINDEX`

3. **Renamed private method**: `emitUpdateType` -> `emitWithIntent` (clearer name for new semantics)

### Unchanged
- Extension functions `emitFileModified(File)` and `emitFileModified(Note)` remain unchanged
- Public API remains the same (callers unaffected)

### Effect
Events from `ManualFileChangesEventEmitter` will now be wrapped in `StagedEntrySource.FromExplicitRequest` (higher precedence) instead of `StagedEntrySource.FromFileWatcher` (lower precedence) when processed by `FileChangeStagingArea`.

## Verification
- Build: SUCCESSFUL
- Tests: PASSED (`IndexChangeRequestEventIntegTest`, `NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest`)
