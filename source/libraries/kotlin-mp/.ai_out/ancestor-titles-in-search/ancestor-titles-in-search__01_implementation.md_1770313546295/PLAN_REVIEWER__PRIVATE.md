# PLAN_REVIEWER: Private Context

## Review Session Summary

Conducted thorough review of implementation plan for "Ancestor Titles in Search" feature.

## Key Code Locations Verified

1. **FileChangeEventProcessorL0** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL0.kt`)
   - `processInternal()` method at line ~55 is where the notification call should be inserted
   - Currently calls: `updateFileToNoteMap(events)` then `updateNoteNameIndex(events)`
   - New call must go BEFORE these

2. **Initializer.kt** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt`)
   - FileChangeEventProcessorL0 instantiated at line ~377 in `startFileChangeListener()` method
   - Access to `internalObjects.manualFileChangesEventEmitter` and `workspaceSupporters.noteNameIndex`

3. **NoteNameIndexImpl** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/NoteNameIndexImpl.kt`)
   - Uses `mutex.withLock` pattern for all public methods
   - Has internal `rawLogic` that can access `getFromChildIndex()`
   - New methods should follow same mutex pattern

4. **IndexDocumentFieldName** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/data/IndexDocumentFieldName.kt`)
   - Already has placeholder comments for TITLE_WITH_ANCESTORS and TITLE_WITH_ANCESTORS_EXACT at lines 38-42
   - This suggests the feature was already planned

5. **SearchBoostConfig** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt`)
   - Data class with default boost values
   - Has `standard()` and `legacy()` factory methods
   - New boost properties should have sensible defaults

6. **SearchBoostConfigExtensions** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchBoostConfigExtensions.kt`)
   - Exhaustive `when` statement - will get compile error when new enum values added (good!)

7. **InternalObjects** (`thorgCore/src/jvmMain/kotlin/com/thorg/core/data/InternalObjects.kt`)
   - Has `manualFileChangesEventEmitter` and `noteNameIndex` directly accessible

## Potential Implementation Gotchas

1. **Note.filePath vs Note.fullFilePathStr:** Both exist on Note interface. The plan uses `note.filePath` which returns `FilePath` type (has `absoluteNormalizedPathStr`). PathToNoteMap has overload that accepts `FilePath`.

2. **AbstractNote delegation:** Verified that AbstractNote already delegates children()/parents() to noteNameIndex. New ancestorsAndMe()/descendants() methods should follow same pattern.

3. **IndexDocumentFactory.buildDocument is suspend:** This is fine since it already calls `note.lastVisitedMillis()` which is suspend. Adding `note.ancestorsAndMe()` (also suspend) follows the pattern.

## Notes for Future Reference

- The feature has placeholder comments in `IndexDocumentFieldName.kt` suggesting it was pre-planned
- Multi-vault scenarios are handled by existing `parentsOf()` logic returning multiple parents
- Stub notes already have `title` property returning last segment of note name

## Unresolved Questions

1. **Anchor point generation process:** Planner asked, reviewer doesn't have this information. Need human input.
