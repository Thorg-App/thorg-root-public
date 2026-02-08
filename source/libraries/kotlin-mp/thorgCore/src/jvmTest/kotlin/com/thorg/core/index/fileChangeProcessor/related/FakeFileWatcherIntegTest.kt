package com.thorg.core.index.fileChangeProcessor.related

import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.file.watcher.impl.FakeFileWatcherThatPretendsButDoesNotWatch
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.core.Constants
import com.thorg.core.mutate.impl.emitFileModified
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.delay

/**
 * Test to make sure the fake [FakeFileWatcherThatPretendsButDoesNotWatch] works as expected. */
@OptIn(ExperimentalKotest::class)
class FakeFileWatcherIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(FakeFileWatcherIntegTest::class)

      // It's in test but low priority so putting into as "Load Test"
      describe(FakeFileWatcherIntegTest::class.simpleName!!).config(isLoadTestEnabled()) {
        val note1 = kernel.testNoteFactory.createTestNote("note-1")
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        it("test that fake file watcher does not detect the event") {
          val stringThatShouldNotExist = "hi-world-2"

          note1.note.file.appendText(stringThatShouldNotExist)

          delay(Constants.TestConstants.Delay.FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT * 2)

          kernel.getByIdOrThrow(note1.note.id).markdownContentRaw() shouldNotContain stringThatShouldNotExist

          kernel.fileChangesEventEmitter.emitFileModified(note1.note.file)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // sanity check that after emitting event the content is there.
          kernel.getByIdOrThrow(note1.note.id).markdownContentRaw() shouldContain stringThatShouldNotExist
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            fileWatcherFactory = FakeFileWatcherFactory(),
          ),
      ),
  )
