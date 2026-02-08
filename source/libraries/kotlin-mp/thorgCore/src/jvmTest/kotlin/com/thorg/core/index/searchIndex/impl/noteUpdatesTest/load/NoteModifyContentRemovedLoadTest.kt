package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.load

import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.testTools.extensionMethods.sample
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.sla.data.toRetryableTestConfig
import com.thorg.sla.impl.ThorgSLA
import com.thorg.test.integsetup.TestNoteProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class NoteModifyContentRemovedLoadTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NoteModifyContentRemovedLoadTest::class)

      describe("NoteModifyContentRemovedLoadTest").config(isLoadTestEnabled()) {
        val testNoteProvider = TestNoteProvider.instance()

        ThorgSLA.IndexUpdate.modifyNoteRemoveDataAndReflectInIndex.forEach { sla ->
          run {
            val testName =
              "Should be able to clear index of deleted content post modification (note count: ${sla.howManyNotes})"

            itWithRetry(
              testName,
              preTestBlock = {
                // In this test we will want to have a brand-new kernel for each run so that
                // we can test from a clean slate.
                reInitializeKernel()
              },
              testBlock = {
                val vault = kernel.workspace().getVaults().first()

                // Staging notes that are ready to be copied to final destination.
                val preCopied =
                  testNoteProvider.preCopyToStaging(
                    sla.howManyNotes,
                    vault.directory,
                  )

                // We are measuring SLA for deleting content. Hence, first we will move the notes
                // in with some added content that we will later remove.
                val movedWithReverseId =
                  preCopied.appendedReverseId.moveToDestinationDirectory(
                    kernel.fileChangesEventEmitter,
                  )

                // Wait for the newly added notes to settle into the index.
                kernel.awaitZeroOutstandingEventsWithoutDelay()

                // Sanity check that we can find the note that we just moved in.
                kernel.asserter.assertSearchable(movedWithReverseId.searchTestNotes.first())

                // Sanity check that our upcoming assertions will throw prior to us making changes.
                // This same assertion should pass after making the change.
                shouldThrow<AssertionError> {
                  kernel.asserter.assertNotSearchableByReverseId(movedWithReverseId.searchTestNotes.first())
                }

                // At this point we have a settled index, we are ready to start modifying the notes.
                kernel.executeAndWaitForThorgToSettlePriorToAssert(
                  funcToExecute = {
                    // Move in the original notes, which will essentially remove the added reverse-id
                    val moved = preCopied.stagedAsIs.moveToDestinationDirectory(kernel.fileChangesEventEmitter)

                    moved
                  },
                  assertionBlock = { moved ->
                    moved.searchTestNotes
                      .sample()
                      .forEach { note ->
                        // Make sure that the note is not searchable anymore as we have removed the
                        // reverse id.
                        kernel.asserter.assertNotSearchableByReverseId(note)

                        // Sanity assert that note is searchable, doing general search.
                        kernel.asserter.assertSearchable(note)
                      }
                  },
                  slaConfig = sla,
                )
              },
              retryableTestConfig = sla.toRetryableTestConfig(),
            )
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forLoadTest(
        thorgTestContext =
          ThorgTestContext(
            // TURN OFF: file watching, so that we have control over events that emitted.
            // We are testing our infrastructure here NOT the file watching itself.
            fileWatcherFactory = FakeFileWatcherFactory(),
          ),
      ),
  )
