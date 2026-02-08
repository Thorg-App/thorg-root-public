package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.load

import com.asgard.core.file.Directory
import com.asgard.core.testTools.tmpTestDir
import com.asgard.testTools.extensionMethods.sample
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.sla.data.toRetryableTestConfig
import com.thorg.sla.impl.ThorgSLA
import com.thorg.sla.impl.ThorgSLA.IndexUpdate.NoteDeletion.HOW_MANY_NON_DELETION_NOTES
import com.thorg.test.integsetup.TestNoteProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest

val tmpDirsToDeletePostTest = mutableListOf<Directory>()

@OptIn(ExperimentalKotest::class)
class NoteDeleteLoadTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(NoteDeleteLoadTest::class)

      afterSpec {
        tmpDirsToDeletePostTest.forEach { it.deleteRecursively() }
      }

      describe("NoteDeleteLoadTest").config(isLoadTestEnabled()) {
        val testNoteProvider = TestNoteProvider.instance()

        ThorgSLA.IndexUpdate.NoteDeletion.deleteNotesAndReflectInIndex.forEach { sla ->
          run {
            val testName =
              "Should be able to clear notes of content from deleted note (note count: ${sla.howManyNotes})"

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
                // In the deletion test we will want to copy more notes and delete only a subset
                // of the notes, to allow us to check that the other notes are not affected.
                val preCopied =
                  testNoteProvider.preCopyToStaging(
                    sla.howManyNotes + HOW_MANY_NON_DELETION_NOTES,
                    vault.directory,
                  )

                // Add the notes to index.
                val originalMoved = preCopied.stagedAsIs.moveToDestinationDirectory(kernel.fileChangesEventEmitter)

                // Wait for the newly added notes to settle into the index.
                kernel.awaitZeroOutstandingEventsWithoutDelay()

                // Sanity check that we can find the note that we just moved in.
                kernel.asserter.assertSearchable(originalMoved.searchTestNotes.first())

                // Sanity check that our upcoming assertions will throw prior to us making changes.
                // This same assertion should pass after making the change.
                shouldThrow<AssertionError> {
                  kernel.asserter.assertNotInIndex(originalMoved.searchTestNotes.first())
                }

                val tmpTestDir = tmpTestDir().mkdirs()
                tmpDirsToDeletePostTest.add(tmpTestDir)

                // At this point we have a settled index, we are ready to start deleting.
                kernel.executeAndWaitForThorgToSettlePriorToAssert(
                  funcToExecute = {
                    val toDelete = originalMoved.searchTestNotes.take(sla.howManyNotes)

                    toDelete.forEach { note ->
                      // Using a move instead of delete for faster processing in the function to execute.
                      note.file.moveTo(tmpTestDir)
                    }

                    kernel.fileChangesEventEmitter
                      .emitFilesDeleted(toDelete.map { it.file.path })

                    toDelete
                  },
                  assertionBlock = { deleted ->
                    deleted
                      .sample()
                      .forEach { note ->
                        kernel.asserter.assertNotInIndex(note)
                      }

                    // Sanity checked that the last elements that we didn't delete are still in the index:
                    originalMoved.searchTestNotes.takeLast(HOW_MANY_NON_DELETION_NOTES).forEach { note ->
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
    config = ThorgKernelDescribeSpecConfig.forLoadTest(),
  )
