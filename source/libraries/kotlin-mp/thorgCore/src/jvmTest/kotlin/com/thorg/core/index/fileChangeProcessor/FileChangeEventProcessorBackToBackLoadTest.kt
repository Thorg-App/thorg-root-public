package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.testTools.isLoadTestEnabled
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.firstVault
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class FileChangeEventProcessorBackToBackLoadTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(FileChangeEventProcessorBackToBackLoadTest::class)
      val howManyTimeToRunModification = 1000

      describe(FileChangeEventProcessorBackToBackLoadTest::class.simpleName!!).config(isLoadTestEnabled()) {

        describe("load test note changing and being able to check the note id idx") {

          val note1 =
            kernel.noteMutator.createNewNote("note-1", "0", vault = kernel.firstVault())

          kernel.awaitZeroOutstandingEventsNoMinDelay(5.seconds)

          it("should be able to modify the note content and see the changes [$howManyTimeToRunModification] times.") {
            for (testIterationNum in 1..howManyTimeToRunModification) {
              if (testIterationNum % 100 == 0) {
                out.info("Completed $testIterationNum / $howManyTimeToRunModification iterations")
              }

              val newNoteContent = "note-content-val-$testIterationNum"

              kernel.noteMutator.updateNoteContentAndWriteToFile(
                note1,
                newNoteContent,
              )
              kernel.awaitZeroOutstandingEventsNoMinDelay(5.seconds)

              val retrievedNote =
                kernel
                  .workspace()
                  .supporters.noteIdIndex
                  .getById(note1.id)

              // should not be null
              retrievedNote shouldNotBe null
              retrievedNote!!.markdownContentRaw() shouldBe newNoteContent
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(
      thorgTestContext = ThorgTestContext(
        fileWatcherFactory = FakeFileWatcherFactory()
      )
    ),
  )
