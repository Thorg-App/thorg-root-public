package com.thorg.core.visitHistory.integ.visitHistoryService.autoUnfocus

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.extensions.getAutoUnfocusTtl
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalKotest::class, ExperimentalTime::class)
class VisitHistory_FocusEventsKeepFocusAlive_IntegTest :
  ThorgKernelDescribeSpec(
    {

      describe(VisitHistory_FocusEventsKeepFocusAlive_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("GIVEN a note with multiple rapid FOCUS events (TTL reset)") {
          val note = kernel.testNoteFactory.createTestNote("ttl-reset-test").note
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          describe("WHEN we send multiple FOCUS events that reset the timer") {
            val firstFocusTime = System.currentTimeMillis()

            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = note.filePath,
                action = VisitAction.FOCUS,
                timestampMillisSinceEpoch = firstFocusTime,
              ),
            )

            delay(150L) // Wait half the TTL before sending another FOCUS
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = note.filePath,
                action = VisitAction.FOCUS,
                timestampMillisSinceEpoch = System.currentTimeMillis(),
              ),
            )

            delay(150L) // Wait half the TTL before sending another FOCUS
            val lastFocusTime = System.currentTimeMillis()
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = note.filePath,
                action = VisitAction.FOCUS,
                timestampMillisSinceEpoch = lastFocusTime,
              ),
            )

            // Wait for full TTL to trigger auto-unfocus, plus buffer for processing
            delay(500L)
            kernel.visitHistoryService.awaitUnfocusWriteCompletion()
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("THEN the note should be auto-unfocused after the final TTL expires") {
              val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
              val pairsForNote = bundle.pairsForNote[note.id]!!

              // One FOCUS + auto-UNFOCUS becomes 1 pair
              pairsForNote.shouldHaveSize(1)
              pairsForNote[0].focusTimestampMillis shouldBe firstFocusTime

              val min = lastFocusTime + kernel.getAutoUnfocusTtl()
              pairsForNote[0].unfocusTimestampMillis shouldBeGreaterThanOrEqual min
              val bufferForDelayToWakeUp = 500 // Increased buffer for real-time
              pairsForNote[0].unfocusTimestampMillis shouldBeLessThan min + bufferForDelayToWakeUp
            }

            describe("And then we wait out multiple of extra delays") {
              val someMultiplier = 2
              delay(kernel.getAutoUnfocusTtl() * someMultiplier)

              it("we should still have just 1 pair, no new ones") {
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id]!!
                pairsForNote.shouldHaveSize(1)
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
                    .withMinVisitHistoryThreshold(1.milliseconds)
                    .withAutoFocusTTLThreshold(300.milliseconds),
              ),
          ),
      ),
  )
