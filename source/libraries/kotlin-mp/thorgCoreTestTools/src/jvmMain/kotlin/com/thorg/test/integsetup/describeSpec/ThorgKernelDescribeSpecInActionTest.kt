package com.thorg.test.integsetup.describeSpec

import com.thorg.core.testExtensions.createNewNote
import com.thorg.sla.data.SLAConfigImpl
import com.thorg.test.integsetup.await.file_change_processed.FileChangeProcessedForNoteNameByCountAwaiter
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

class ThorgKernelDescribeSpecInActionTest :
  ThorgKernelDescribeSpec({

    describe("desc-1") {
      it("it-1") {
        val noteName = "note-1"

        var assertionBlockCalled = false
        kernel.executeAndWaitForAwaitingListener(
          // Function to execute.
          suspend {
            kernel.createNewNote(
              noteName,
              "content-1",
            )
            Unit
          },
          // Event listener that we will wait on.
          FileChangeProcessedForNoteNameByCountAwaiter(
            outFactory = outFactory,
            noteName,
            1,
          ),
          assertionBlock = {
            // After the processing is deemed complete we can perform assertions
            // without guessing delays.
            kernel.asserter.assertOneAndOnlyOneNoteName(
              noteName,
            )
            assertionBlockCalled = true
          },
          slaConfig =
            SLAConfigImpl(
              howManyNotes = 1,
              howLongToWaitPerAttempt = 1.seconds,
            ),
        )

        withClue("assertionBlockCalled should be true") {
          assertionBlockCalled shouldBe true
        }
      }
    }
  })
