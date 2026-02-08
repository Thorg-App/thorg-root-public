package com.thorg.core.orchestration.events.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.extensionMethods.sample
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

/**
 * [load-test-parallel-write](thorg://notes/rpb3lkupet4ic15fcirwjj8)
 *
 * In this load test we will write multiple files in parallel and
 * send events on those files, making sure they were able to be processed. */
@AnchorPoint("anchor_point.pKnFiQIH2YcL1RpkY8gsB01j")
@OptIn(ExperimentalKotest::class)
class FileChangeListenerParallelWriteLoadTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(FileChangeListenerParallelWriteLoadTest::class)

      val numberOfFiles = 200
      val sampleCount = 10

      describe("GIVEN [$numberOfFiles] notes").config(isLoadTestEnabled()) {
        val notes =
          (0..numberOfFiles).map {
            kernel.noteMutator.createNewNote(
              "note-$it",
              "original-$it",
              vault = kernel.vaults().first(),
            )
          }
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        it("sanity check not searchable by reversed ID") {
          notes.sample(sampleCount).forEach { note ->
            kernel.asserter.assertNotSearchableByReversedID(note)
          }
        }
        describe("WHEN we write to all of them in parallel") {

          val latchToWrite = CompletableDeferred<Unit>()
          val jobs =
            notes.map { note ->
              launch(Dispatchers.IO) {
                // Wait for the signal to start writing
                latchToWrite.await()

                kernel.noteMutator.updateNoteContentAndWriteToFile(note, note.id.reversed())
              }
            }
          latchToWrite.complete(Unit)
          jobs.joinAll()

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("We should be able to search by the new content") {
            notes.sample(sampleCount).forEach { note ->
              kernel.asserter.assertSearchableByReversedID(note)
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
