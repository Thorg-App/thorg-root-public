# ROOT_CAUSE_INVESTIGATOR Internal State

## Status
COMPLETE - Root cause verified and documented

## Files Analyzed

1. **FileChangeStagingArea.kt** - Contains the buggy `addSource()` method
   - Lines 139-147: Deduplication logic using only sequence number
   - No awareness of source type (`FromFileWatcher` vs `FromExplicitRequest`)
   - No awareness of semantic intent (`TO_INDEX` vs `TO_DEINDEX`)

2. **StagedEntrySource.kt** - Defines the two source types
   - `FromFileWatcher`: intent derived from file presence (`isFilePresent()`)
   - `FromExplicitRequest`: intent explicitly provided in event

3. **StagedEntry.kt** - Wrapper that delegates to source

4. **IndexChangeRequestEvent.kt** - Event for explicit index/deindex requests
   - Has explicit `intent: IndexIntent` field

5. **FileNotificationEvent.kt** - Event from file watcher
   - Intent derived from `FileWatcherEventType` (FileCreated/Modified = TO_INDEX, FileDeleted = TO_DEINDEX)

6. **Event.kt** - Base class with `eventSequenceNum` auto-incrementing counter
   - Global atomic counter ensures all events have unique, monotonically increasing sequence numbers

7. **IndexChangeRequestEventIntegTest.kt** - The failing test
   - Test "SHOULD de-index file that is currently indexed"
   - Creates note, then immediately emits TO_DEINDEX
   - Race: file watcher may emit FileModified AFTER TO_DEINDEX

8. **FileChangeStagingAreaTest.kt** - Unit tests
   - Only tests `FileNotificationEvent` via `add(event)`
   - Does NOT test `FromExplicitRequest` via `addSource()`
   - Does NOT test interaction between the two source types

9. **BackgroundFileChangeProcessorCoroutine.kt** - Flushes staging area
   - Runs in a loop with configurable delay between flushes
   - Events arriving after TO_DEINDEX but before flush will be deduplicated

## Key Insights

1. **Sequence Numbers Are Creation-Time, Not Semantic-Time**
   - When `kernel.createNewNote()` is called, multiple events are created
   - File watcher may create events with higher sequence numbers (created later) that arrive in the staging area later
   - The TO_DEINDEX event created between these file watcher events has a lower sequence number

2. **The Fix Should Preserve Existing Behavior Where Possible**
   - Same-type event deduplication should continue to use sequence numbers
   - Only cross-type deduplication needs priority adjustment

3. **Edge Cases to Consider**
   - Two explicit requests for same path (same type) -> last one wins (sequence number)
   - Explicit TO_INDEX followed by explicit TO_DEINDEX -> last one wins
   - File watcher events only -> last one wins (existing behavior)

## Verification Steps Taken

1. Read REPRODUCER__PUBLIC.md for context
2. Read FileChangeStagingArea.kt to understand deduplication logic
3. Read StagedEntrySource.kt to understand source types and intent derivation
4. Read Event.kt to understand sequence number assignment
5. Read IndexChangeRequestEventIntegTest.kt to understand the test scenario
6. Read BackgroundFileChangeProcessorCoroutine.kt to understand flush timing
7. Analyzed the log evidence from REPRODUCER showing the exact sequence of events

## Confirmation Checklist

- [x] Read the staging area code
- [x] Understood how StagedEntrySource works
- [x] Understood how IndexIntent is determined
- [x] Traced the event flow
- [x] Verified this is the TRUE root cause (not a symptom)
- [x] Analyzed potential fix approaches
- [x] Documented findings in PUBLIC.md
