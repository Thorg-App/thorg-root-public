package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.time.Stopwatch
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.isEnduranceTestEnabled
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.getHealthVerifier
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.preCopyNotesToStagingDir
import com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util.verifyHealth
import com.thorg.core.index.searchIndex.impl.queryExecutor.SearchQueryExecutorImpl
import com.thorg.sla.impl.ThorgSLA
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.*
import kotlin.random.Random

/**
 * [NotesAddModifyDeleteOnSeparateThreadsEnduranceTest](thorg://notes/k1tgnkrn928jux5nvridg6y)
 *
 * Endurance test for concurrently processing note updates with randomized operation order
 * and assertions.
 *
 * For each note (pre-copied separately), a coroutine is launched
 * (1:1 note test note to co-routine) that repeatedly (until endurance period expires):
 *
 * 1. **ADD Operation:**
 *    Copies the original (staged-as-is) note to the destination.
 *
 * 2. **Randomized Sequence (50% chance each):**
 *    - **Sequence A (ADD → MODIFY → DELETE):**
 *      - Performs a MODIFY operation (copy with appended reverse ID).
 *      - Deletes the modified note.
 *      - Final expected state: note is deleted (not in the index).
 *
 *    - **Sequence B (ADD → DELETE → MODIFY):**
 *      - Deletes the added note.
 *      - Performs a MODIFY operation (copy with appended reverse ID).
 *      - Final expected state: note is modified and searchable.
 *
 * 3. **Randomized Delay & Assertion (50% chance):**
 *    If assertion chosen, delays for a configured duration and then:
 *      - For Sequence A: asserts the note is not in the index.
 *      - For Sequence B: asserts the note is searchable and reverse-ID searchable.
 *
 * Otherwise, the thread immediately proceeds to the next iteration.
 *
 * Concurrently, the main thread performs periodic health checks until the endurance period expires,
 * after which all note-processing coroutines are cancelled.
 */
@AnchorPoint("anchor_point.IKWysr2Z0jzHTJjGAZnDZ8HA.E")
@OptIn(ExperimentalKotest::class)
class NotesAddModifyDeleteOnSeparateThreadsEnduranceTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NotesAddModifyDeleteOnSeparateThreadsEnduranceTest::class)
      val simpleClassName = NotesAddModifyDeleteOnSeparateThreadsEnduranceTest::class.simpleName!!

      describe("test_class=[$simpleClassName]").config(isEnduranceTestEnabled()) {
        val enduranceConfig = ThorgSLA.ThorgEnduranceSLA.addModifyDeleteConfigSeparateThread

        it("test_class=[$simpleClassName] for enduranceConfig=[$enduranceConfig]") {
          // Create health verifier using thresholds from the SLA config.
          val healthVerifier = getHealthVerifier(enduranceConfig.healthVerifierThresholds)

          // Pre-copy each note separately.
          val preCopiedList =
            (1..enduranceConfig.howManyNotes).map { i ->
              preCopyNotesToStagingDir(IntRange(i, i))
            }

          // Launch a separate coroutine per note.
          val jobs =
            preCopiedList.map { preCopied ->
              launch(Dispatchers.IO) {
                // Process the note continuously until the coroutine is cancelled.
                while (isActive) {
                  // ***** ADD Operation *****
                  // Copy the original (staged-as-is) note.
                  val added = preCopied.stagedAsIs.copyToDestinationDirectory()

                  // Randomly choose the sequence ordering:
                  // true => Sequence A: ADD -> MODIFY -> DELETE
                  // false => Sequence B: ADD -> DELETE -> MODIFY
                  //
                  // Note: "MODIFY" is actually copying a "modified" note into place. Hence, it's ok for it
                  // to happen after the DELETE operation.
                  val sequenceIsModifyThenDelete = Random.nextBoolean()

                  // Determine final note state based on sequence.
                  val finalNote =
                    if (sequenceIsModifyThenDelete) {
                      // Sequence A: Perform MODIFY then DELETE.
                      val modified = preCopied.appendedReverseId.copyToDestinationDirectory()
                      val modifiedNote = modified.searchTestNotes.first()
                      // Delete the modified note.
                      modifiedNote.file.delete()
                      // Final state is deletion.
                      modifiedNote
                    } else {
                      // Sequence B: Perform DELETE then MODIFY.
                      val addedNote = added.searchTestNotes.first()
                      // Delete the added note.
                      addedNote.file.delete()
                      // Then perform MODIFY.
                      val modified = preCopied.appendedReverseId.copyToDestinationDirectory()
                      val modifiedNote = modified.searchTestNotes.first()
                      // Final state is modified.
                      modifiedNote
                    }

                  // Randomly decide with 50% chance to delay and perform assertions.
                  if (Random.nextBoolean()) {
                    delay(enduranceConfig.delayInEachThreadPriorToAssertions)

                    if (sequenceIsModifyThenDelete) {
                      // For Sequence A, final state should be deletion.
                      kernel.asserter.assertNotInIndex(finalNote)
                    } else {
                      // For Sequence B, final state should be modified.
                      kernel.asserter.assertSearchable(finalNote)
                      kernel.asserter.assertSearchableByReversedID(finalNote)
                    }
                  }
                }
              }
            }

          // Main thread: perform periodic health checks until the endurance period expires.
          // If health check fails, cancel the jobs.
          val stopwatch = Stopwatch().start()
          try {
            while (stopwatch.elapsed() < enduranceConfig.howLongToEndure) {
              verifyHealth(out, healthVerifier)

              delay(1000) // Prevent tight loop.
            }
          } finally {
            // Cancel all note-processing coroutines after the endurance period.
            jobs.forEach { it.cancelAndJoin() }
          }

          verifyFilteredLogLevels()
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forEnduranceTest(
      thorgTestContext = ThorgTestContext(
        // We are going to perform our own filtered verification in this test.
        // see more at
        // [move-forward-if-noteid-not-found-after-search](thorg://notes/t0kvtq8q0u1guympflrca8q)
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DONT_VERIFY
      )
    ),
  )

/**
 * Verify filtered log levels,
 * see more at:
 * [move-forward-if-noteid-not-found-after-search](thorg://notes/t0kvtq8q0u1guympflrca8q) */
private suspend fun ThorgKernelDescribeSpec.verifyFilteredLogLevels() {
  val filteredIssueLogLevels = testOutManager.accumulatedLines()
    .filter { it.logLevel.isIssue }
    .filter { it.message != SearchQueryExecutorImpl.LOG_MESSAGE_WHEN_SEARCH_INDEXED_NOTE_ID_NOT_FOUND }
  if (filteredIssueLogLevels.isNotEmpty()) {
    throw AssertionError(
      "Found issue log levels during endurance test:\n" +
        filteredIssueLogLevels.joinToString("\n") { it.toJson() }
    )
  }
}
