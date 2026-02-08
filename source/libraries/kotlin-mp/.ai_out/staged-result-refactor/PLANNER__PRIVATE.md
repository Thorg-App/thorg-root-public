# PLANNER Private State - Shallow Parsed Refactor

## Session Info
- Date: 2026-01-14
- Focus: Refactoring ShallowParsedFileChangeEvents and notification types to use StagedEntry

## Files Explored

### Core Notification Types
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/notification/ShallowParsedNoteExistsEvent.kt`
  - Holds `event: FileNotificationEvent` and `note: Note`
  
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/fileChangeProcessor/data/notification/ShallowParsedFileAbsentNotification.kt`
  - Holds `event: FileNotificationEvent`, `filePath: FilePath`, `absenceFoundFrom: AbsenceFoundFrom`
  - Has enum `AbsenceFoundFrom { FROM_EVENT, FROM_PARSING }`
  
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/data/ShallowParsedNonMarkdownNotification.kt`
  - Simple: just holds `event: FileNotificationEvent`
  
- `thorgCore/src/commonMain/kotlin/com/thorg/core/index/data/ShallowParsedNonParseableNotification.kt`
  - Simple: just holds `event: FileNotificationEvent`

### Processed Event Type
- `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/FileNotificationProcessedEvent.kt`
  - Holds `processed: FileNotificationEvent`, `note: Note?`, `processingType: ProcessingType`
  - Has `filePresence` derived from `processed.filePresence`
  - Implements `AsgardCompactSerializable` with `CompactFileChangeProcessedEvent`

### Staging Infrastructure (already refactored in previous PR)
- `StagedEntry.kt` - Wrapper around `StagedEntrySource`, provides `fileNotificationEventOrNull()` and `requireFileNotificationEvent()`
- `StagedEntrySource.kt` - Sealed interface with `FromFileWatcher` implementation
- `StagedResult.kt` - Contains `toDeindex` and `toIndex` lists of `StagedEntry`
- `IndexIntent.kt` - Enum with `TO_INDEX` and `TO_DEINDEX`

### Processing Pipeline
- `FileChangeEventShallowParser.kt` - Creates notification types from `StagedEntry`, currently extracts `FileNotificationEvent`
- `FileChangeEventProcessorL0.kt` - Calls `events.toProcessedEvents()`, returns `List<FileNotificationProcessedEvent>`
- `FileChangeEventProcessorL1.kt` - Creates `FileNotificationProcessedEvent` from `StagedEntry` for ignored events
- `FrontMatterUpdatedFieldLogic.kt` - Transforms events via `copyForUpdatedFieldRevision()`, creates new `ShallowParsedNoteExistsEvent`

### Downstream Consumers
- `EnsureNoteIndexedLogic.mapEventToResult()` - Maps `FileNotificationProcessedEvent` to `FileIndexingResult`
- `SingleFileProcessedAwaiter.kt` - Listens for processed events
- Various awaiter classes in `thorgCoreTestTools`

## Key Insights

1. **The `StagedEntry` abstraction is already in place** - previous refactor created this foundation
2. **Notification types are the bridge** - they hold `FileNotificationEvent` but should hold `StagedEntry`
3. **`toProcessedEvents()` is the aggregation point** - creates processed events from all notification types
4. **`FrontMatterUpdatedFieldLogic` creates synthetic events** - need to handle this carefully when refactoring
5. **Serialization needs consideration** - `CompactFileChangeProcessedEvent` embeds `FileNotificationEvent`

## Design Decisions Made

1. **Use `StagedEntry` in notifications** (not `StagedEntrySource`)
   - Consistent with rest of codebase
   - Provides convenient accessors
   
2. **Rename to `StagedEntryProcessedEvent`**
   - Source-agnostic naming
   - Clear semantic shift
   
3. **Handle divergence at source level, not processing level**
   - `StagedEntrySource` handles the differences
   - Processing is uniform

## Potential Issues Identified

1. **`AbsenceFoundFrom` enum** in `ShallowParsedFileAbsentNotification`
   - For `FROM_EVENT`, it's definitely from file watcher
   - For `FROM_PARSING`, it could be either source
   - May need to reconsider this distinction for index intent sources

2. **`copyForUpdatedFieldRevision()` pattern**
   - Currently creates new `FileNotificationEvent`
   - Need to create new `StagedEntry` that wraps the revised event
   - Source should remain `FromFileWatcher` with revised event

3. **Serialization backward compatibility**
   - May need versioning or migration strategy
   - Left as open question in plan

## Next Steps (for implementor)

1. Start with Phase 1 (notification types) - compiler errors will guide the rest
2. Phase 3 (processed event rename) is the most impactful change
3. Test coverage exists - existing tests should guide refactoring
