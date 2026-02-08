# Plan: ManualFileChangesEventEmitter to emit IndexChangeRequestEvent

## Goal
Change `ManualFileChangesEventEmitter` to emit `IndexChangeRequestEvent` instead of `FileNotificationEvent`, giving manual file change events higher precedence in `FileChangeStagingArea`.

## Current State
- `ManualFileChangesEventEmitter` emits `FileNotificationEvent` with `FileWatcherEventType`
- These events get wrapped in `StagedEntrySource.FromFileWatcher` (lower precedence)

## Target State
- `ManualFileChangesEventEmitter` emits `IndexChangeRequestEvent` with `IndexIntent`
- These events get wrapped in `StagedEntrySource.FromExplicitRequest` (higher precedence)

## Mapping
| Method | Current Event | New Event |
|--------|---------------|-----------|
| `emitFilesCreated` | `FileNotificationEvent(FileCreated)` | `IndexChangeRequestEvent(TO_INDEX)` |
| `emitFilesModified` | `FileNotificationEvent(FileModified)` | `IndexChangeRequestEvent(TO_INDEX)` |
| `emitFilesDeleted` | `FileNotificationEvent(FileDeleted)` | `IndexChangeRequestEvent(TO_DEINDEX)` |

## Implementation Steps
1. Update imports in `ManualFileChangesEventEmitter.kt`
2. Replace `FileNotificationEvent` emission with `IndexChangeRequestEvent` emission
3. Simplify the private method since we now deal with `IndexIntent` directly
4. Verify tests still pass

## Notes
- No API changes needed - callers still use same methods
- Class name remains `ManualFileChangesEventEmitter` (caller perspective unchanged)
- Extension functions `emitFileModified(File)` and `emitFileModified(Note)` remain unchanged
