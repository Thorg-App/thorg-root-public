package com.thorg.core.visitHistory.integ.searchRelated

import com.asgard.core.util.time.currentMillis
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.shouldHaveSize
import com.thorg.core.kernel.search
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration

private const val CONTENT = "same content for both notes"

/**
 * [visitedDateSortThreshold](thorg://notes/vlmnvb2tpg9shwalt2wvarg)
 * */
@OptIn(ExperimentalKotest::class)
class VisitHistorySearchOrderAfterNoteModifyIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistorySearchOrderAfterNoteModifyIntegTest::class)

      describe(VisitHistorySearchOrderAfterNoteModifyIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("WHEN we modified note files") {
          val note1 = kernel.testNoteFactory.createTestNote("note-1", markdownRawContent = CONTENT).note
          val note2 = kernel.testNoteFactory.createTestNote("note-2", markdownRawContent = CONTENT).note

          enqueueFocusUnfocus(note1)
          enqueueFocusUnfocus(note2)

          it("Start out note2 has later visit data and hence should be on top") {
            val reply = kernel.search(SimpleSearchRequestUI(CONTENT))

            reply.shouldHaveSize(2)

            reply.noteBundle
              .asNotes()
              .first()
              .noteNameOriginalCase shouldBe "note-2"
          }

          describe("WHEN we modify note-1 to have newer visit date than note-2") {
            enqueueFocusUnfocus(note1)

            it("note-1 should now be on top") {
              val reply = kernel.search(SimpleSearchRequestUI(CONTENT))

              reply.shouldHaveSize(2)

              reply.noteBundle
                .asNotes()
                .first()
                .noteNameOriginalCase shouldBe "note-1"
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl
                    .defaultForTests()
                    .withMinVisitHistoryThreshold(Duration.ZERO),
              ),
          ),
      ),
  )

private suspend fun ThorgKernelDescribeSpec.enqueueFocusUnfocus(note: Note) {
  kernel.visitHistoryService.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      path = note.filePath,
      action = VisitAction.FOCUS,
      timestampMillisSinceEpoch = currentMillis(),
    ),
  )
  delay(1)

  kernel.visitHistoryService.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      path = note.filePath,
      action = VisitAction.UNFOCUS,
      timestampMillisSinceEpoch = currentMillis(),
    ),
  )
  delay(1)
  kernel.visitHistoryService.awaitUnfocusWriteCompletion()
  kernel.awaitZeroOutstandingEventsWithoutDelay()
}

data class FocusUnfocusTimes(
  val focus: Long,
  val unfocus: Long,
)
