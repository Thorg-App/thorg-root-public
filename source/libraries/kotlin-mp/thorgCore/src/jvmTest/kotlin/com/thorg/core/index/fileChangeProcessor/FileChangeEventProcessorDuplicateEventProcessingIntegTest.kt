package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.LogLevel
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.testExtensions.pathForNote
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.await.file_change_processed.FileChangeProcessedForFileByCountAwaiter
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope

/** Defines how many simulated duplicated events we want to send. */
private const val HOW_MANY_SIMULATED_EVENTS = 5

/**
 * Even though we will emit multiple [[HOW_MANY_SIMULATED_EVENTS]], [[FileChangeEventListener]]
 * will use [[FileChangeStagingArea]] to condense/deduplicate the events for the
 * same path, without them even being processed. We could emit NO_OP deduplicated
 * for each of those cases but don't have an application level use for such [[StagedEntryProcessedEvent]]
 * and it would make the code and the usage of [[StagedEntryProcessedEvent]] more complicated.*/
private const val HOW_MANY_PROCESSED_FROM_SIMULATED = 1

val config =
  ThorgKernelDescribeSpecConfig(
    kernelFactoryMethod = {
      ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
        listOf(WorkspaceStateMarker.SearchIsReady),
        "FileChangeEventProcessorDuplicateEventProcessingIntegTest",
        thorgTestContext = it,
      )
    },
  )

/**
 * Tests for [[FileChangeEventProcessor]] processing duplicate events. */
@OptIn(ExperimentalKotest::class)
class FileChangeEventProcessorDuplicateEventProcessingIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe("FileChangeEventProcessor testing for duplicate event handling").config(isIntegTestEnabled()) {

        val howManyTimesToRunTest = 1
        for (runIndex in 1..howManyTimesToRunTest) {
          // This test sometimes fails. Hence, we are running it multiple times in a row to
          // catch the failures. I am not sure exactly why it fails, so taking the KISS approach
          // of re-running the test to catch the failure.
          runTestsForDuplicateEventHandling(kernel, runIndex)
        }
      }
    },
    config = config,
  )

private suspend fun DescribeSpecContainerScope.runTestsForDuplicateEventHandling(
  kernel: ThorgKernelForTests,
  runIndex: Int,
) {
  fun formatNoteNameForTest(prefix: String): String = "$prefix-runIdx_$runIndex"

  describe("runTestsForDuplicateEventHandling-runIdx_$runIndex") {
    val vault = kernel.workspace().getVaults().first()

    it("Creating a note with duplicate events should NOT cause any issues") {
      kernel.testOutManager.clearAccumulatedLines()

      val noteName = formatNoteNameForTest("test_note_creation_duplicate_events")
      val pathForNote = vault.pathForNote(noteName)

      val note = kernel.createNewNote(noteName, vault = vault)

      run {
        val waiterForLegitimateEvent = FileChangeProcessedForFileByCountAwaiter(pathForNote, 1)
        kernel.registerEventListener(waiterForLegitimateEvent)
        waiterForLegitimateEvent.waitForFileChangeProcessed()
      }

      run {
        val waiterSimulatedEvents =
          FileChangeProcessedForFileByCountAwaiter(
            pathForNote,
            HOW_MANY_PROCESSED_FROM_SIMULATED,
          )
        kernel.registerEventListener(waiterSimulatedEvents)

        (1..HOW_MANY_SIMULATED_EVENTS).forEach { _ ->
          kernel.emitEvent(
            FileNotificationEvent(
              note.filePath,
              FileWatcherEventType.FileCreated,
              extraDebugInfo = "simulated_event",
            ),
          )
        }

        // Wait for processing to complete.
        waiterSimulatedEvents.waitForFileChangeProcessed()
      }

      kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
      kernel.asserter.assertOneAndOnlyOneNoteName(noteName)
    }

    it("Modifying a note with duplicate events should NOT cause issues") {
      kernel.testOutManager.clearAccumulatedLines()

      val noteName = formatNoteNameForTest("test_note_modification_duplicate_events")
      val pathForNote = vault.pathForNote(noteName)

      run {
        val waiterForLegitimateEvent = FileChangeProcessedForFileByCountAwaiter(pathForNote, 1)
        kernel.registerEventListener(waiterForLegitimateEvent)

        kernel.createNewNote(noteName, vault = vault)

        waiterForLegitimateEvent.waitForFileChangeProcessed()
      }

      run {
        val waiterSimulatedEvents = FileChangeProcessedForFileByCountAwaiter(pathForNote, HOW_MANY_PROCESSED_FROM_SIMULATED)
        kernel.registerEventListener(waiterSimulatedEvents)

        (1..HOW_MANY_SIMULATED_EVENTS).forEach { _ ->
          kernel.emitEvent(
            FileNotificationEvent(
              pathForNote,
              FileWatcherEventType.FileModified,
              extraDebugInfo = "simulated_event",
            ),
          )
        }

        waiterSimulatedEvents.waitForFileChangeProcessed()
      }

      kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
      kernel.asserter.assertOneAndOnlyOneNoteName(noteName)
    }

    it("Deleting a note with duplicate event should NOT cause issues") {
      kernel.testOutManager.clearAccumulatedLines()

      val noteName = formatNoteNameForTest("test_note_deletion_with_duplicate_events")
      val pathForNote = vault.pathForNote(noteName)

      run {
        kernel.createNewNote(noteName, vault = vault)

        kernel.awaitZeroOutstandingEventsWithMinDelay()
      }

      run {
        pathForNote.toFile().delete()

        kernel.awaitZeroOutstandingEventsWithMinDelay()
      }

      run {
        // Emit the duplicate event multiple times.
        (1..HOW_MANY_SIMULATED_EVENTS).forEach { _ ->
          kernel.emitEvent(
            FileNotificationEvent(
              pathForNote,
              FileWatcherEventType.FileDeleted,
              extraDebugInfo = "simulated_event",
            ),
          )
        }

        kernel.awaitZeroOutstandingEventsWithMinDelay()
      }

      kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.DATA_ERROR)
      kernel.asserter.assertNoNoteName(noteName)
    }
  }
}
