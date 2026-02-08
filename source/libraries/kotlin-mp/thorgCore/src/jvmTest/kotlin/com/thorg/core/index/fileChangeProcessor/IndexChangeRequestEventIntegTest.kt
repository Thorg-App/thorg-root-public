package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.file
import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.file.watcher.FileWatcherEventType
import com.asgard.core.out.LogLevel
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.data.FileNotificationEvent
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.testExtensions.pathForNote
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest

/**
 * Integration tests for [IndexChangeRequestEvent].
 *
 * Verifies that explicit index/de-index requests work correctly,
 * including deduplication with file notification events.
 *
 * @see IndexChangeRequestEvent_Deindex_LoadTest for load testing of the de-index scenario
 *      (created to help reproduce intermittent failures in the de-index test)
 */
@OptIn(ExperimentalKotest::class)
class IndexChangeRequestEventIntegTest : ThorgKernelDescribeSpec(
  {
    describe("IndexChangeRequestEvent").config(isIntegTestEnabled()) {
      val vault = kernel.workspace().getVaults().first()

      describe("TO_INDEX intent") {
        it("SHOULD index file that exists but was not previously indexed") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_explicit_index_untracked"
          val pathForNote = vault.pathForNote(noteName)

          // Create file directly on disk without triggering file watcher
          val frontmatter = """
            |---
            |id: explicit_index_test_1
            |created: 1688620116019
            |updated: 1688620116019
            |---
            |# $noteName
            |
            |Content for explicit index test.
          """.trimMargin()
          file(pathForNote).writeText(frontmatter)

          // Verify note is NOT yet indexed
          kernel.asserter.assertNoNoteName(noteName)

          // WHEN: Emit IndexChangeRequestEvent with TO_INDEX
          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = pathForNote,
              intent = IndexIntent.TO_INDEX,
              extraDebugInfo = "test_explicit_index_untracked",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: File should be indexed
          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }

        it("SHOULD re-index file that is already indexed with updated content") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_explicit_reindex"

          // GIVEN: Note exists and is indexed
          val note = kernel.createNewNote(noteName, vault = vault)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          // Modify file directly on disk (simulating external change)
          val updatedContent = """
            |---
            |id: ${note.id}
            |created: 1688620116019
            |updated: ${System.currentTimeMillis()}
            |---
            |# $noteName Updated
            |
            |This content was updated externally.
          """.trimMargin()
          file(note.filePath).writeText(updatedContent)

          // WHEN: Emit IndexChangeRequestEvent with TO_INDEX
          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = note.filePath,
              intent = IndexIntent.TO_INDEX,
              extraDebugInfo = "test_explicit_reindex",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Index should still have the note
          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }
      }

      describe("TO_DEINDEX intent") {
        it("SHOULD de-index file that is currently indexed") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_explicit_deindex"

          // GIVEN: Note is indexed
          val note = kernel.createNewNote(noteName, vault = vault)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          // WHEN: Emit IndexChangeRequestEvent with TO_DEINDEX
          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = note.filePath,
              intent = IndexIntent.TO_DEINDEX,
              extraDebugInfo = noteName,
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Note should no longer be in index
          kernel.asserter.assertNotIndexed(note)

          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }

        it("SHOULD handle de-index request for non-indexed file gracefully") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_deindex_nonexistent"
          val pathForNote = vault.pathForNote(noteName)

          // GIVEN: File not in index (never created)
          kernel.asserter.assertNoNoteName(noteName)

          // WHEN: Emit IndexChangeRequestEvent with TO_DEINDEX
          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = pathForNote,
              intent = IndexIntent.TO_DEINDEX,
              extraDebugInfo = "test_deindex_nonexistent",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: No error, no-op
          kernel.asserter.assertNoNoteName(noteName)

          // No errors should be logged for de-indexing non-existent file
          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }

        it("SHOULD handle de-index request for path outside any vault gracefully") {
          kernel.testOutManager.clearAccumulatedLines()

          // GIVEN: A file path that is completely outside any registered vault
          // This simulates the scenario after vault deregistration where the vault
          // no longer exists but de-index events are still being processed
          val outsideVaultPath = file("/tmp/completely-outside-any-vault/nonexistent.md").path

          // WHEN: Emit IndexChangeRequestEvent with TO_DEINDEX for path outside vault
          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = outsideVaultPath,
              intent = IndexIntent.TO_DEINDEX,
              extraDebugInfo = "test_deindex_outside_vault",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: No errors or warnings should be logged
          // The event should be processed gracefully as a no-op
          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }
      }

      describe("deduplication") {
        it("SHOULD deduplicate multiple IndexChangeRequestEvents for same file path") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_dedup_explicit_requests"
          val pathForNote = vault.pathForNote(noteName)

          // Create file on disk
          val frontmatter = """
            |---
            |id: dedup_test_1
            |created: 1688620116019
            |updated: 1688620116019
            |---
            |# $noteName
          """.trimMargin()
          file(pathForNote).writeText(frontmatter)

          // WHEN: Emit multiple IndexChangeRequestEvents for same path in quick succession
          repeat(5) {
            kernel.emitEvent(
              IndexChangeRequestEvent(
                filePath = pathForNote,
                intent = IndexIntent.TO_INDEX,
                extraDebugInfo = "dedup_test_iteration_$it",
              ),
            )
          }

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Note should be indexed (only latest processed due to deduplication)
          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }

        it("SHOULD deduplicate IndexChangeRequestEvent with FileNotificationEvent for same path") {
          kernel.testOutManager.clearAccumulatedLines()

          val noteName = "test_dedup_mixed_events"
          val pathForNote = vault.pathForNote(noteName)

          // Create file on disk
          val frontmatter = """
            |---
            |id: dedup_mixed_test_1
            |created: 1688620116019
            |updated: 1688620116019
            |---
            |# $noteName
          """.trimMargin()
          file(pathForNote).writeText(frontmatter)

          // WHEN: Emit FileNotificationEvent then IndexChangeRequestEvent for same path
          kernel.emitEvent(
            FileNotificationEvent(
              filePath = pathForNote,
              updateType = FileWatcherEventType.FileCreated,
              extraDebugInfo = "file_notification_first",
            ),
          )

          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = pathForNote,
              intent = IndexIntent.TO_INDEX,
              extraDebugInfo = "explicit_request_second",
            ),
          )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Note should be indexed (events deduplicated by path)
          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
        }
      }
    }
  },
  config = ThorgKernelDescribeSpecConfig(
    thorgTestContext = ThorgTestContext(
      // We must have fake file watcher factory here as otherwise we could end up
      // getting create file event from OS watcher AFTER the de-indexing event is processed.
      // But before we assert that file is de-indexed.
      fileWatcherFactory = FakeFileWatcherFactory()
    ),
    kernelFactoryMethod = {
      ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
        listOf(WorkspaceStateMarker.SearchIsReady),
        "IndexChangeRequestEventIntegTest",
        thorgTestContext = it
      )
    },
  ),
)
