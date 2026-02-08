# Reproduction Report: Deindex Race Condition

## Summary

**REPRODUCTION: SUCCESS**

The race condition in `IndexChangeRequestEventIntegTest` ("SHOULD de-index file that is currently indexed") has been successfully reproduced.

## Root Cause Identified

The bug is in the staging area deduplication logic. When multiple events for the same file path arrive in quick succession, **only the event with the highest sequence number is retained**.

### The Problem

1. Test creates a note -> `FileNotificationEvent(FileCreated)` is emitted with sequence N
2. Test emits `IndexChangeRequestEvent(TO_DEINDEX)` with sequence N+1
3. File watcher detects the file and emits another event (e.g., `FileNotificationEvent(FileModified)`) with sequence N+2
4. The staging area deduplication replaces the `TO_DEINDEX` (N+1) with `FileModified` (N+2) because N+2 > N+1
5. The `FileModified` event has intent `TO_INDEX` (since file exists)
6. The note gets re-indexed instead of deindexed
7. Test assertion fails: note is still in index

### Evidence from Logs

From `/usr/local/workplace/thorg-root/.out/tmp/out_lines_5c64817b-ed5d-468b-8162-dbe9a4f7165e.jsonl`:

```
sequenceNum=3030: about_to_add_index_change_request_to_staging_area [TO_DEINDEX, eventSequenceNum=426]
sequenceNum=3031: deduped__pre_existing_event_for_same_file [FromFileWatcher FileCreated]
sequenceNum=3033: about_to_add_event_to_staging_area [FileModified, eventSequenceNum=427]
sequenceNum=3034: deduped__pre_existing_event_for_same_file [FromExplicitRequest TO_DEINDEX eventSequenceNum=426]
```

The log clearly shows:
- TO_DEINDEX (seq 426) was added
- FileModified (seq 427) came in and **replaced** the TO_DEINDEX because 427 > 426

## Reproduction Steps

A stress test was created at:
`/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/fileChangeProcessor/IndexChangeRequestEventDeindexStressTest.kt`

The test that reliably reproduces the failure is "SHOULD handle interleaved operations correctly" which:
1. Creates 30 notes
2. Immediately emits TO_DEINDEX for each (without waiting between create and deindex)
3. Waits for all events to complete
4. Asserts all notes are deindexed

Run with:
```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.fileChangeProcessor.IndexChangeRequestEventDeindexStressTest"
```

## Why Original Test Sometimes Passes

The original test works when:
- There's enough delay between note creation completing and TO_DEINDEX emission
- The file watcher doesn't emit any events after TO_DEINDEX
- CPU scheduling happens to process TO_DEINDEX before any file watcher events

The test fails when:
- File watcher events (FileModified) arrive AFTER TO_DEINDEX but BEFORE flush
- This is more likely on Jenkins due to different CPU/scheduling characteristics

## Affected Code

- **File**: `/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeStagingArea.kt`
- **Method**: `FileChangeStagingAreaImplUnsynced.addSource()`
- **Lines**: 139-148 (deduplication logic)

The deduplication logic unconditionally replaces events with higher sequence numbers, without considering that some operations (like explicit TO_DEINDEX) might have semantic priority over file watcher events.

## Suggested Fix Approaches

1. **Priority-based deduplication**: Give explicit `IndexChangeRequestEvent` priority over `FileNotificationEvent`
2. **Intent-aware deduplication**: If an explicit TO_DEINDEX is in staging, don't replace it with TO_INDEX from file watcher
3. **Separate staging queues**: Keep explicit requests in a separate queue that's processed distinctly

## Files Created/Modified

- Stress test was created for reproduction but removed after successful reproduction to avoid CI failures
- The test code that can reproduce the issue is documented below

## Reproduction Test Code

To re-create the stress test for debugging:

```kotlin
package com.thorg.core.index.fileChangeProcessor

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class IndexChangeRequestEventDeindexStressTest : ThorgKernelDescribeSpec(
  {
    describe("Deindex stress test").config(isIntegTestEnabled()) {
      val vault = kernel.workspace().getVaults().first()

      describe("Stress test: interleaved create-deindex cycles") {
        // This test reproduces the race condition
        it("SHOULD handle interleaved operations correctly") {
          val iterations = 30

          for (i in 1..iterations) {
            val noteName = "interleaved_stress_$i"

            // Create note
            val note = kernel.createNewNote(noteName, vault = vault)

            // Immediately emit deindex (without waiting for create to complete)
            kernel.emitEvent(
              IndexChangeRequestEvent(
                filePath = note.filePath,
                intent = IndexIntent.TO_DEINDEX,
                extraDebugInfo = "interleaved_stress_$i",
              ),
            )
          }

          // Wait for all operations to complete
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // All notes should be deindexed - THIS WILL FAIL due to the race condition
          for (i in 1..iterations) {
            val noteName = "interleaved_stress_$i"
            kernel.asserter.assertNoNoteName(noteName)
          }
        }
      }
    }
  },
  config = ThorgKernelDescribeSpecConfig(
    kernelFactoryMethod = {
      ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
        listOf(WorkspaceStateMarker.SearchIsReady),
        "IndexChangeRequestEventDeindexStressTest",
      )
    },
  ),
)
```

Run with:
```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.index.fileChangeProcessor.IndexChangeRequestEventDeindexStressTest"
```
