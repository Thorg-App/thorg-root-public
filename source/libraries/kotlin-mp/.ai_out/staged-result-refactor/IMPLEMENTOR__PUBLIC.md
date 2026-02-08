# IMPLEMENTOR__PUBLIC: Staged Result Refactor (Phase 2)

## Summary

Successfully refactored the shallow parsing flow to accept `StagedEntry` directly instead of extracting `FileNotificationEvent` at multiple points. This is a follow-up to the initial `StagedResult` refactoring.

## Changes Made

### Modified Files
| File | Changes |
|------|---------|
| `NoteShallowParserL3VaultAware.kt` | Changed method signature from `shallowParseForEventsUnordered(List<FileNotificationEvent>)` to `shallowParseForEntriesUnordered(List<StagedEntry>)`. Updated implementation to use `entry.filePath` instead of `event.filePath`. |
| `FileChangeEventShallowParser.kt` | Removed early event extraction (`result.toIndex.map { it.requireFileNotificationEvent() }`). Now passes `result.toIndex` directly. Updated all conversion functions to extract event via `requireFileNotificationEvent()` at the final conversion points. |

## Key Design Decisions

1. **Renamed method**: `shallowParseForEventsUnordered` -> `shallowParseForEntriesUnordered` to accurately reflect the new parameter type

2. **Event extraction at final conversion points**: All four notification conversion functions now extract the event at the point of notification creation:
   - `toShallowParsedNoteExistsEvent()`
   - `toAbsentNotification()`
   - `toNonMarkdownNotification()`
   - `toNonParseableNotification()`

3. **Downstream types unchanged**: `ShallowParsedNoteExistsEvent.event`, `ShallowParsedFileAbsentNotification.event`, etc. still use `FileNotificationEvent` - the extraction happens transparently at creation

## Test Results

- `FileChangeStagingAreaTest`: All tests pass
- `FileChangeProcessorEdgeCaseFileDeletedAfterModifyEventIntegTest`: All tests pass
- `thorgCore:jvmTest`: Full module test suite passes

## Future Work

This refactoring prepares for future `IndexIntent` events (e.g., vault registration/deregistration) that won't have `FileNotificationEvent`. When those are implemented:

1. The conversion functions that call `requireFileNotificationEvent()` will need to handle the case where source is not `FromFileWatcher`
2. Consider adding `fileNotificationEventOrNull()` variants for graceful degradation
3. Some notification types may need to be extended to support non-file-watcher sources

## Commits

- `64af5bfd2` - Refactor shallow parsing to accept StagedEntry directly
