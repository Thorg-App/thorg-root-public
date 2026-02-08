# IMPLEMENTOR__PRIVATE: Staged Result Refactor (Phase 2)

## Implementation State

**STATUS: COMPLETE**

Commit: `64af5bfd2` - "Refactor shallow parsing to accept StagedEntry directly"

## Files Changed

### Modified Files
- `thorgCore/src/commonMain/kotlin/com/thorg/core/markdown/shallowParse/NoteShallowParserL3VaultAware.kt`
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventShallowParser.kt`

## Implementation Details

### NoteShallowParserL3VaultAware Changes
- Renamed method: `shallowParseForEventsUnordered` -> `shallowParseForEntriesUnordered`
- Changed parameter: `List<FileNotificationEvent>` -> `List<StagedEntry>`
- Changed return type: `List<ShallowParsedResult<FileNotificationEvent>>` -> `List<ShallowParsedResult<StagedEntry>>`
- Updated variable names: `eventToVault` -> `entryToVault`, `eventsForVault` -> `entriesForVault`
- Uses `entry.filePath` instead of `event.filePath`

### FileChangeEventShallowParser Changes
- Removed: `val toIndexEvents = result.toIndex.map { it.requireFileNotificationEvent() }`
- Now passes `result.toIndex` directly to `shallowParseForEntriesUnordered()`
- All filter/conversion functions updated to work with `ShallowParsedResult<StagedEntry>`
- Event extraction moved to conversion functions via `metadata.requireFileNotificationEvent()`

## Key Decisions

1. **Method rename**: Accurately reflects new parameter type
2. **Late extraction pattern**: Event is extracted only at notification creation, not before parsing
3. **No changes to downstream types**: Notification types still hold `FileNotificationEvent`

## Verification

- Compilation: PASS
- Unit tests: PASS
- Integration tests: PASS (full `thorgCore:jvmTest`)

## Notes for Future Iterations

1. When `FromIndexIntent` is implemented, the conversion functions that call `requireFileNotificationEvent()` will throw if called with non-file-watcher sources
2. Will need to either:
   - Add new notification types for IndexIntent events, OR
   - Make `event` field optional in existing notification types
3. The `StagedEntry.filePath` property makes it easy to work with entries regardless of source type
