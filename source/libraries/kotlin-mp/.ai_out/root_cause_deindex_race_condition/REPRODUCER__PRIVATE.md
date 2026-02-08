# Reproduction Work - Private Notes

## Status: REPRODUCTION SUCCESS

## Investigation Path

1. Read the original test `IndexChangeRequestEventIntegTest.kt` to understand the test structure
2. Traced the event flow:
   - `emitEvent(IndexChangeRequestEvent)` -> channel
   - `IndexChangeRequestEventListener.eventHandler()` -> `stagingArea.addSource()`
   - `BackgroundFileChangeProcessorCoroutine` -> flush -> process
   - `FileChangeEventProcessorL1.process()` -> `FileChangeEventProcessorL0.processThatWeCareAbout()`
   - Updates to SearchIndex, NoteNameIndex, PathToNoteMap

3. Created stress test with multiple scenarios:
   - Sequential create/deindex (50 iterations) - PASSES
   - Concurrent creates then deindexes (20 notes) - PASSES
   - Interleaved create-deindex without wait (30 iterations) - FAILS

4. Analyzed the failure logs to identify root cause

## Root Cause

The `FileChangeStagingArea` deduplication logic at line 139-148 in `FileChangeStagingAreaImplUnsynced`:

```kotlin
if (newEntry.sequenceNum > existingEntry.sequenceNum) {
  // IF received event is newer: replace the existing entry.
  stagedPathToEntry[absoluteNormalizedPathStr] = newEntry
}
```

This replaces ANY entry with a higher sequence number, regardless of:
- The type of entry (explicit request vs file watcher)
- The intent (TO_DEINDEX vs TO_INDEX)

When a file watcher `FileModified` event arrives AFTER an explicit `TO_DEINDEX` request:
- FileModified has higher sequence number
- FileModified.intent = TO_INDEX (file exists)
- TO_DEINDEX is replaced, note stays indexed

## Test Execution Results

```
Run 1: stress_test_run1.log - All 50 sequential tests PASS
Run 2: stress_test_run2.log - Interleaved test FAILS
  - FAILED: SHOULD handle interleaved operations correctly
  - Error: Expected no note with name interleaved_stress_1, but found 1
```

## Key Log Evidence

From dump file `out_lines_5c64817b-ed5d-468b-8162-dbe9a4f7165e.jsonl`:

The sequence for `interleaved_stress_1`:
1. seq 3018: creating_new_note [interleaved_stress_1]
2. seq 3019: writing_new_note_to_file
3. seq 3020: emitting FileNotificationEvent[FileCreated, eventSeq=424]
4. seq 3023: emitting IndexChangeRequestEvent[TO_DEINDEX, eventSeq=426]
5. seq 3027: emitting FileNotificationEvent[FileModified, eventSeq=427]
6. seq 3034: **deduped__pre_existing_event_for_same_file** [FromExplicitRequest TO_DEINDEX replaced]

The FileModified (427) overwrote TO_DEINDEX (426).

## Why Jenkins Fails More Often

Jenkins environment likely has:
- Different CPU scheduling that delays the processing coroutine
- More file system events due to different FS or load
- Different timing between event emission and staging area flush

Locally, the test passes because:
- Background processor flushes quickly
- File watcher events arrive after flush completes
- Less contention on CPU

## Stress Test Location

`/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventDeindexStressTest.kt`

## Fix Considerations

The fix should ensure that explicit `IndexChangeRequestEvent` with `TO_DEINDEX` intent is not overwritten by subsequent file watcher events.

Options:
1. Check intent and source type during deduplication
2. Give explicit requests permanent priority
3. Use separate staging areas for explicit vs file watcher events
4. Add a "pending deindex" set that prevents re-indexing
