package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.load

import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.out.LogLevel
import com.asgard.testTools.extensionMethods.sample
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.index.fileChangeProcessor.related.FakeFileWatcherIntegTest
import com.thorg.sla.data.SLAConfig
import com.thorg.sla.data.toRetryableTestConfig
import com.thorg.sla.impl.ThorgSLA
import com.thorg.test.integsetup.TestNoteProvider
import com.thorg.test.integsetup.await.file_change_processed.FileChangeProcessedForNoteNamesAwaiter
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest

private const val HOW_MANY_NOTES_TO_SAMPLE_FOR_SEARCH_ASSERT = 10

/**
 * Creates notes as a batch and then checks that notes are searchable.
 *
 * Note this test samples [[HOW_MANY_NOTES_TO_SAMPLE_FOR_SEARCH_ASSERT]]
 * (does not check all notes during the search, to keep the test time down).
 * */
@OptIn(ExperimentalKotest::class)
class NoteBatchCreateSearchLoadTest :
  ThorgKernelDescribeSpec(
    {
      val describeSpec = this

      describe("NoteBatchCreateSearchLoadTest").config(isLoadTestEnabled()) {
        var tester = Tester(describeSpec)

        ThorgSLA.IndexUpdate.createNotesAndBeAbleToLookThemUp.forEach { sla ->
          run {
            val testName =
              "Should be able to search for all notes that were created in batch (note count: ${sla.howManyNotes})"

            itWithRetry(
              testName,
              preTestBlock = {
                // In this test we will want to have a brand-new kernel for each run so that
                // we can test the performance using the same notes for creation.
                reInitializeKernel()
                tester = Tester(describeSpec)
              },
              testBlock = {
                tester.createNoteBatchAssertNoteArePresentBySearch(sla)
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

private class Tester(
  private val describeSpec: ThorgKernelDescribeSpec,
) {
  private val kernel = describeSpec.kernel
  private val outFactory = describeSpec.outFactory

  suspend fun createNoteBatchAssertNoteArePresentBySearch(config: SLAConfig) {
    val testNoteProvider = TestNoteProvider.instance()
    val vault = kernel.workspace().getVaults().first()

    // Pre-copy the notes to a staging directory. We are not monitoring this directory for
    // changes. We copy to this directory to give file event listener more challenge.
    // As we will move the files rather than copy the files to the destination directory.
    // And the file move is going to be able to be much faster and hence more batch like
    // than copying the files.
    val preCopied =
      testNoteProvider
        .preCopyToStaging(
          config.howManyNotes,
          vault.directory,
        ).stagedAsIs

    // Create an awaiter based off the note names that we are going to be copying.
    val awaiter =
      FileChangeProcessedForNoteNamesAwaiter.create(
        preCopied.noteNames(),
        outFactory = outFactory,
        // root.md is required for something to be deemed a valid vault in dendron.
        // Hence, we start out load testing with a valid vault that has root.md.
        // root.mdd is filtered out by the testNoteProvider, as we don't want to
        // overwrite pre-existing note id of [root.md] note. For some reason sometimes
        // (every 20th time we run entire NoteBatchCreateSearchLoadTest) during load
        // testing we get an event for [root.md]. Which makes the FileChangeProcessedForNoteNamesAwaiter
        // report an error as we haven't registered root as a note name to wait for. Therefore,
        // for now we are going to ignore "root" note name events.
        //
        // I am not entirely sure why we get event for root at times, Hypothesis: file system takes longer
        // to see that file has been added, and we start the testing for this vault. And get an
        // event from has come from initialization of this vault.
        noteNamesToIgnore =
          listOf(
            "root",
          ),
      )

    // Sanity check at least one assertion that we are aiming to use after the test would fail
    // prior to the population of notes has taken place.
    shouldThrow<AssertionError> {
      kernel.asserter.assertOneAndOnlyOneNoteName(
        preCopied.noteNames().first(),
      )
    }

    // Perform the copy and wait (up to SLA) for the index to update.
    kernel.executeAndWaitForAwaitingListener(
      funcToExecute = {
        preCopied.moveToDestinationDirectory(kernel.fileChangesEventEmitter)
      },
      awaitingEventListener = awaiter,
      assertionBlock = { copied ->
        // Test sampled notes for searchability
        copied.searchTestNotes
          .sample(HOW_MANY_NOTES_TO_SAMPLE_FOR_SEARCH_ASSERT)
          .forEach { testNote ->

            kernel.asserter.assertOneAndOnlyOneNoteName(
              testNote.noteName,
            )
            kernel.asserter.assertSearchable(
              testNote,
            )
          }

        describeSpec.verifyNoOutLinesAtOrAbove(LogLevel.DATA_ERROR)
      },
      slaConfig = config,
    )

    // Hack to allow better debugging, to prevent these from being "optimized out"
    // in the middle of the function (to allow putting breakpoint and see them)
    listOf(
      awaiter,
      config,
    )
  }
}
