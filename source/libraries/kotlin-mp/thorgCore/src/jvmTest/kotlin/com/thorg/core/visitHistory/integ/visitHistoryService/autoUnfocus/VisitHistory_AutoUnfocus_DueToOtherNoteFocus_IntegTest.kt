package com.thorg.core.visitHistory.integ.visitHistoryService.autoUnfocus

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitAction.FOCUS
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Test case for [AutoUnfocus: On Selection of New Note](thorg://notes/q1du9hbvayilqgbn9eu9qij) */
@AnchorPoint("anchor_point.nKv3QbKjMbLOCRsXaK3k1J9U.E")
@OptIn(ExperimentalKotest::class)
class VisitHistory_AutoUnfocus_DueToOtherNoteFocus_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_AutoUnfocus_DueToOtherNoteFocus_IntegTest::class)

      describe(VisitHistory_AutoUnfocus_DueToOtherNoteFocus_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("Auto unfocus") {
          describe("Auto Unfocus scenario: when some other note is focused") {
            describe("GIVEN 2 notes with 1st note having a single focus event (without unfocus)") {
              val note1 = kernel.testNoteFactory.createTestNote("auto-unfocus_when_another_is_focused-1").note
              val note2 = kernel.testNoteFactory.createTestNote("auto-unfocus_when_another_is_focused-2").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              val recordedMillisProvider = RecordingCurrentMillisProvider()

              val note1FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
              kernel.visitHistoryService
                .enqueueUnresolvedEvent(
                  UnresolvedPendingVisitEvent(
                    path = note1.filePath,
                    action = FOCUS,
                    timestampMillisSinceEpoch = note1FocusTime,
                  ),
                )
              delay(1)

              describe("WHEN we focus the second note without unfocusing the first") {
                val timestampOfFocusOf2ndNote = recordedMillisProvider.getCurrentMillisAndRecord()
                kernel.visitHistoryService
                  .enqueueUnresolvedEvent(
                    UnresolvedPendingVisitEvent(
                      note2.filePath,
                      FOCUS,
                      timestampOfFocusOf2ndNote,
                    ),
                  )
                delay(1)
                kernel.visitHistoryService
                  .enqueueUnresolvedEvent(
                    UnresolvedPendingVisitEvent(
                      note2.filePath,
                      VisitAction.UNFOCUS,
                      timestampOfFocusOf2ndNote,
                    ),
                  )
                kernel.visitHistoryService.awaitUnfocusWriteCompletion()
                delay(1)

                it("THEN the first note should have an auto-unfocus (at the time of the 2nd note focus)") {
                  kernel.awaitZeroOutstandingEventsWithoutDelay()

                  val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                  val pairsForNote = bundle.pairsForNote[note1.id]!!

                  // One FOCUS + auto-UNFOCUS becomes one pair
                  pairsForNote.shouldHaveSize(1)

                  pairsForNote[0].focusTimestampMillis shouldBe note1FocusTime
                  // Auto-unfocus timestamp = when 2nd note was focused
                  pairsForNote[0].unfocusTimestampMillis shouldBe timestampOfFocusOf2ndNote
                }
              }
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
                    .withMinVisitHistoryThreshold(1.milliseconds),
              ),
          ),
      ),
  )
