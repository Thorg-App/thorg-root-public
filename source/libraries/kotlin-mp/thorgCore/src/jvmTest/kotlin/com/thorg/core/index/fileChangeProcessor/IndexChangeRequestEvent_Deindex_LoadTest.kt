package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.out.LogLevel
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest

/**
 * Load test for de-indexing via [IndexChangeRequestEvent].
 *
 * This test exists to help reproduce intermittent failures observed in
 * [IndexChangeRequestEventIntegTest] specifically in the "SHOULD de-index file that is currently indexed" test.
 *
 * The test runs the de-index scenario 100 times to help catch race conditions
 * or timing-related issues that may not appear in a single test run.
 *
 * ## Why FakeFileWatcherFactory is used
 *
 * This test uses [FakeFileWatcherFactory] to avoid a race condition with the real file watcher:
 *
 * 1. `createNewNote()` writes file and emits explicit `IndexChangeRequestEvent(TO_INDEX)`
 * 2. Real file watcher (OS-level FSEvents on macOS) detects file creation **asynchronously**
 * 3. Explicit TO_INDEX is processed, note is indexed
 * 4. `awaitZeroOutstandingEventsWithoutDelay()` completes
 * 5. TO_DEINDEX is emitted, processed, note is de-indexed
 * 6. `awaitZeroOutstandingEventsWithoutDelay()` completes
 * 7. **RACE**: Delayed file watcher event arrives and triggers re-indexing!
 *
 * The staging area's deduplication only works when both events are in the staging area
 * **at the same time**. If the file watcher event arrives in a separate flush window,
 * it causes re-indexing. macOS FSEvents can have variable latency, especially under load.
 *
 * ### Another approach: Fixing in core
 * We could add some sort of mechanism to have explicit de-index events supress file notifications for
 * a short period of time such that if this scenario happens in production it won't cause a re-index.
 * However, I think for now this scenario is VERY unlikely as de-indexing would mostly happen
 * during de-registeration of the vault ([thorg.workspace.vault.deregister](thorg://notes/1b22fik4xbcs7dpuo12n906))
 * And the user would have to:
 * 1) Create a note
 * 2) Derigster the vault before the OS sends the file watch event
 * EXETREMELY-unlikely to happen in real user behavior.
 * Hence, for now we deem sufficient to use fake file watcher factory instead.
 * To AVOID the complexity of addition of such supression which could cause its own set of bugs.
 *
 *
 * @see IndexChangeRequestEventIntegTest
 */
@OptIn(ExperimentalKotest::class)
class IndexChangeRequestEvent_Deindex_LoadTest : ThorgKernelDescribeSpec(
  {
    val out = outFactory.getOutForClass(IndexChangeRequestEvent_Deindex_LoadTest::class)
    val iterationCount = 100

    describe("IndexChangeRequestEvent de-index load test").config(isLoadTestEnabled()) {
      val vault = kernel.workspace().getVaults().first()

      it("SHOULD de-index file that is currently indexed [$iterationCount iterations]") {
        for (iteration in 1..iterationCount) {
          if (iteration % 10 == 0) {
            out.info("Completed [$iteration] / [$iterationCount] de-index iterations")
          }

          kernel.testOutManager.clearAccumulatedLines()
          val noteName = "load_test_deindex_iter_$iteration"

          // GIVEN: Note is indexed
          val note = kernel.createNewNote(noteName, vault = vault)
          kernel.awaitZeroOutstandingEventsWithoutDelay()
          kernel.asserter.assertOneAndOnlyOneNoteName(noteName)

          // WHEN: Emit IndexChangeRequestEvent with TO_DEINDEX
          kernel.emitEvent(
            IndexChangeRequestEvent(
              filePath = note.filePath,
              intent = IndexIntent.TO_DEINDEX,
              extraDebugInfo = "load_test_iteration_$iteration",
            ),
          )
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // THEN: Note should no longer be in index
          kernel.asserter.assertNotIndexed(note)
          kernel.testOutManager.verifyNoLinesAtOrAbove(LogLevel.DATA_ERROR)
        }

        out.info("Load test completed successfully: [$iterationCount] de-index iterations")
      }
    }
  },
  config = ThorgKernelDescribeSpecConfig.forLoadTest(
    kernelFactoryMethod = {
      ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
        listOf(WorkspaceStateMarker.SearchIsReady),
        "IndexChangeRequestEvent_Deindex_LoadTest",
        thorgTestContext = ThorgTestContext(
          // Use FakeFileWatcherFactory to avoid race condition with delayed OS file events.
          // See class KDoc for detailed explanation of the race condition.
          fileWatcherFactory = FakeFileWatcherFactory(),
        ),
      )
    },
  ),
)
