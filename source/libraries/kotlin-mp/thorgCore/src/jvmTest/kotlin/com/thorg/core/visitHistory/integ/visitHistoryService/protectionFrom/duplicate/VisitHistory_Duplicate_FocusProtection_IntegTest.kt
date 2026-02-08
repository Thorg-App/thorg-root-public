package com.thorg.core.visitHistory.integ.visitHistoryService.protectionFrom.duplicate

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

@AnchorPoint("anchor_point.Au0gmVJ3qLdRRLPKCbuHsdDP.E")
@OptIn(ExperimentalKotest::class)
class VisitHistory_Duplicate_FocusProtection_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_Duplicate_FocusProtection_IntegTest::class)

      describe(VisitHistory_Duplicate_FocusProtection_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("Duplicate focus protection") {
          describe("GIVEN a note with FOCUS") {
            val note = kernel.testNoteFactory.createTestNote("duplicate-focus-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val recordedMillisProvider = RecordingCurrentMillisProvider()

            val firstFocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = note.filePath,
                action = FOCUS,
                timestampMillisSinceEpoch = firstFocusTime,
              ),
            )
            delay(1)

            describe("WHEN we try to record another FOCUS event") {
              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  action = FOCUS,
                  timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
                ),
              )
              delay(1)

              val unfocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  action = VisitAction.UNFOCUS,
                  timestampMillisSinceEpoch = unfocusTime,
                ),
              )
              kernel.visitHistoryService.awaitUnfocusWriteCompletion()

              it("THEN the duplicate FOCUS should be ignored, keeping only 1 pair with the first focus") {
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id] ?: emptyList()

                // One FOCUS+UNFOCUS becomes one pair
                pairsForNote.shouldHaveSize(1)
                pairsForNote[0].focusTimestampMillis shouldBe firstFocusTime
                pairsForNote[0].unfocusTimestampMillis shouldBe unfocusTime
              }
            }
          }

          describe("GIVEN a note with no visit history") {
            val note = kernel.testNoteFactory.createTestNote("empty-history-focus-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val recordedMillisProvider = RecordingCurrentMillisProvider()

            describe("WHEN we record a FOCUS event on empty history") {
              val focusTime = recordedMillisProvider.getCurrentMillisAndRecord()
              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  action = FOCUS,
                  timestampMillisSinceEpoch = focusTime,
                ),
              )
              delay(1)

              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  action = VisitAction.UNFOCUS,
                  timestampMillisSinceEpoch = focusTime + 1,
                ),
              )
              kernel.visitHistoryService.awaitUnfocusWriteCompletion()

              it("THEN the FOCUS should be recorded (not ignored) as 1 pair") {
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id] ?: emptyList()

                // One FOCUS+UNFOCUS becomes one pair
                pairsForNote.shouldHaveSize(1)
                pairsForNote[0].focusTimestampMillis shouldBe focusTime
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
                    .withMinVisitHistoryThreshold(0.milliseconds),
              ),
          ),
      ),
  )
