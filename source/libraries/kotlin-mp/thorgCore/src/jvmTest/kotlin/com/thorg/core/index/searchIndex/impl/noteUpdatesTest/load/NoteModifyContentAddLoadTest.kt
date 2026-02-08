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
class NoteModifyContentAddLoadTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NoteModifyContentAddLoadTest::class)

      describe("NoteModifyContentAddLoadTest").config(isLoadTestEnabled()) {
        val testNoteProvider = TestNoteProvider.instance()

        ThorgSLA.IndexUpdate.modifyNoteAddDataAndReflectInIndex.forEach { sla ->
          run {
            val testName =
              "Should be able to search for all notes that were modified (content added) (note count: ${sla.howManyNotes})"

            itWithRetry(
              testName,
              preTestBlock = {
                // In this test we will want to have a brand-new kernel for each run so that
                // we can test from a clean slate.
                reInitializeKernel()
              },
              testBlock = {
                val vault = kernel.workspace().getVaults().first()

                // Staging notes that are ready to be moved to final destination.
                val preCopied =
                  testNoteProvider.preCopyToStaging(
                    sla.howManyNotes,
                    vault.directory,
                  )

                // We are measuring the SLA for modifying notes. Hence, first we need to add
                // the notes to the index for them to be able to be modified. We will add the notes
                // by moving the original notes into the destination directory.
                val originalMoved = preCopied.stagedAsIs.moveToDestinationDirectory(kernel.fileChangesEventEmitter)

                // Wait for the newly added notes to settle into the index.
                kernel.awaitZeroOutstandingEventsWithoutDelay()

                // Sanity check that we can find the note that we just moved in.
                kernel.asserter.assertSearchable(originalMoved.searchTestNotes.first())

                // Sanity check that our upcoming assertions will throw prior to us making changes.
                // This same assertion should pass after making the change.
                shouldThrow<AssertionError> {
                  kernel.asserter.assertSearchableByReversedID(originalMoved.searchTestNotes.first())
                }

                // At this point we have a settled index, we are ready to start
                // modifying the notes. We will use the settling assertion for simplicity,
                // which will wait for index to settle prior to performing our assertions.
                kernel.executeAndWaitForThorgToSettlePriorToAssert(
                  funcToExecute = {
                    // Move in the notes that have the reverse ID appended, to perform
                    // the modification operation.
                    val moved = preCopied.appendedReverseId.moveToDestinationDirectory(kernel.fileChangesEventEmitter)

                    moved
                  },
                  assertionBlock = { moved ->
                    moved.searchTestNotes
                      .sample(10)
                      .forEach { note ->
                        // Assert that we can search for the reversed ID
                        //
                        // As reverse ID is what was modified in the note.
                        kernel.asserter.assertSearchableByReversedID(note)

                        kernel.asserter.assertGetDescendentsContainsReverseIdInSelf(note)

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
    config = ThorgKernelDescribeSpecConfig.forLoadTest(
      thorgTestContext = ThorgTestContext(
        fileWatcherFactory = FakeFileWatcherFactory()
      )
    ),
  )
