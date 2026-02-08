package com.thorg.core.kernel.kernelLifeCycle.close

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.util.time.Stopwatch
import com.asgard.core.util.uuidFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.search
import com.thorg.core.mutate.impl.emitFileModified
import com.thorg.test.integsetup.TestWorkspaceCreator
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

private const val HOW_MANY_ITERATIONS = 25
private const val HOW_MANY_NOTES = 100

/**
 * Load test that validates ThorgKernel's ability to handle repeated open/close cycles
 * with pending indexing work.
 *
 * This test stresses the kernel close mechanism by:
 * 1. Creating a workspace with [HOW_MANY_NOTES] notes
 * 2. Repeating [HOW_MANY_ITERATIONS] times:
 *    - Starting kernel
 *    - Modifying 1 note and verifying search works
 *    - Modifying all notes WITHOUT awaiting settling
 *    - Closing kernel (which must handle pending indexing work)
 *    - Verifying logs for errors
 * 3. Verifying no thread leaks occurred
 * 4. Verifying no DATA_ERROR or higher log levels appeared
 */
@OptIn(ExperimentalKotest::class)
class ThorgKernelCloseLoadTest :
  AsgardDescribeSpec(
    {
      val out = outFactory.getOutForClass(ThorgKernelCloseLoadTest::class)

      describe("ThorgKernelCloseLoadTest").config(enabledIf = { isLoadTestEnabled() }) {
        it("should handle repeated kernel close/open cycles with pending work") {
          // STEP 0: Record initial thread count for leak detection
          val initialThreadCount = getActiveNonDaemonThreadCount()
          out.info(
            "thread_count_baseline",
            Val(initialThreadCount, ValType.COUNT),
          )

          // STEP 1: Create workspace with notes ONCE (reused across iterations)
          val workspaceResponse =
            TestWorkspaceCreator
              .instance()
              .createNewWorkspaceWith1VaultPopulated(
                "ThorgKernelCloseLoadTest",
                howManyNotes = HOW_MANY_NOTES,
              )
          val directoryWorkspace = workspaceResponse.workspace
          val allNotes = workspaceResponse.copied.searchTestNotes

          // STEP 2: Start performance tracking
          val stopwatch = Stopwatch().start()

          // STEP 3: Iteration loop
          repeat(HOW_MANY_ITERATIONS) { iteration ->
            out.info(
              "iteration_start",
              Val(iteration + 1, ValType.COUNT),
              Val(HOW_MANY_ITERATIONS, ValType.COUNT),
            )

            // STEP 3a: Start kernel on the workspace
            val kernel =
              ThorgKernelTestSetup.startKernelWaitFor(
                directoryWorkspace,
                listOf(WorkspaceStateMarker.SearchIsReady),
                thorgTestContext = ThorgTestContext.empty(),
              )

            try {
              // STEP 4: Modify 1 note with UUID, await settling, search verify
              val testUuid = uuidFactory().randomUUID().toString()
              val firstNote = allNotes.first()

              // Append UUID to note content
              firstNote.file.appendText("\n\n$testUuid")

              // Emit file change event manually
              kernel.fileChangesEventEmitter.emitFileModified(firstNote.file)

              // Wait for kernel to settle
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify search finds the UUID
              val searchResults = kernel.search(SimpleSearchRequestUI(testUuid))
              searchResults.noteBundle.asNotes().size shouldBe 1

              // STEP 5: Modify all notes with UUIDs (no settling)
              allNotes.forEach { testNote ->
                val bulkUuid = uuidFactory().randomUUID().toString()
                testNote.file.appendText("\n\n$bulkUuid")
                kernel.fileChangesEventEmitter.emitFileModified(testNote.file)
              }

              // DO NOT await settling - this is the key test
              // Close in finally will handle pending indexing work
            } finally {
              // STEP 6: Close kernel (blocking call should await completion)
              // Ensure cleanup even if test fails
              kernel.close()
            }

            // STEP 7: Check logs after close
            verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)
          }

          // STEP 8: Stop performance tracking
          val elapsed = stopwatch.elapsed()

          // STEP 9: Verify thread count hasn't increased (no leaks)
          val finalThreadCount = getActiveNonDaemonThreadCount()
          val threadIncrease = finalThreadCount - initialThreadCount
          if (threadIncrease > 0) {
            val suspiciousThreads = getSuspiciousThreads()
            throw AssertionError(
              "Thread leak detected: increased by $threadIncrease. " +
                "Initial: $initialThreadCount, Final: $finalThreadCount. " +
                "Suspicious threads: $suspiciousThreads",
            )
          }

          // STEP 10: Final log verification
          verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)

          // STEP 11: Summary logging
          out.infoHighlight(
            "test_completed",
            Val(HOW_MANY_ITERATIONS, ValType.COUNT),
            Val(HOW_MANY_NOTES, ValType.COUNT),
            Val(elapsed, ValType.DURATION),
          )
        }
      }
    },
    AsgardDescribeSpecConfig.FOR_LOAD_TEST,
  ) {
  companion object {
    private fun getActiveNonDaemonThreadCount(): Int = Thread.getAllStackTraces().keys.count { it.isAlive && !it.isDaemon }

    private fun getSuspiciousThreads(): List<String> =
      Thread
        .getAllStackTraces()
        .keys
        .filter { it.isAlive && !it.isDaemon }
        .map { it.name }
        .filter { name ->
          name.contains("pool", ignoreCase = true) ||
            name.contains("executor", ignoreCase = true) ||
            name.contains("worker", ignoreCase = true) ||
            name.contains("thorg", ignoreCase = true)
        }
  }
}
