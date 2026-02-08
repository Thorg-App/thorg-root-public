package com.thorg.core.visitHistory.integ.visitHistoryService.autoUnfocus

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.Constants
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction.FOCUS
import com.thorg.core.visitHistory.data.VisitAction.UNFOCUS
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private val autoUnfocusTTL = 250.milliseconds

// TTL to expire plus a buffer for processing
val bufferTimeForProcessing = Constants.VisitHistory.RESOLVED_SEQUENCE_PROCESSOR_CADENCE * 3
private val delayAutoUnfocusPlusProcessing = autoUnfocusTTL + bufferTimeForProcessing

/**
 * Notes on this feature:
 * - External: [Auto-unfocus: Automatically Records UNFOCUS after a period of inactivity.](thorg://notes/dlmzh8fzpgfvujmarcr4yvq)
 * - Internal: [Auto Unfocus Due to Idle](thorg://notes/bryp9465unrmr1qe2pyfv3r)
 * */
@AnchorPoint("anchor_point.0CZCCWa6jqTGdPI0lOS4epk0.E")
@OptIn(ExperimentalKotest::class)
class VisitHistory_AutoUnfocus_DueToTTL_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_AutoUnfocus_DueToTTL_IntegTest::class)

      describe(VisitHistory_AutoUnfocus_DueToTTL_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("Auto unfocus due to idle (TTL timer)") {
          describe("GIVEN a note that is focused") {
            val note = kernel.testNoteFactory.createTestNote("auto-unfocus-ttl-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            describe("WHEN we focus the note and wait for TTL to expire") {
              val focusTime = System.currentTimeMillis()

              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  FOCUS,
                  focusTime,
                ),
              )

              delay(delayAutoUnfocusPlusProcessing)

              kernel.visitHistoryService.awaitUnfocusWriteCompletion()
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              it("THEN the note should be auto-unfocused after TTL expires") {
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id]!!

                // One FOCUS + auto-UNFOCUS becomes 1 pair
                pairsForNote.shouldHaveSize(1)
                pairsForNote[0].focusTimestampMillis shouldBe focusTime
              }
            }
          }

          describe("GIVEN a note that is focused and then manually unfocused") {
            val note = kernel.testNoteFactory.createTestNote("manual-unfocus-cancels-ttl-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            describe("WHEN we focus then quickly unfocus before TTL expires") {
              val focusTime = System.currentTimeMillis()

              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  FOCUS,
                  focusTime,
                ),
              )
              delay(1L) // Small delay before unfocus
              val unfocusTime = System.currentTimeMillis()
              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note.filePath,
                  action = UNFOCUS,
                  timestampMillisSinceEpoch = unfocusTime,
                ),
              )
              kernel.visitHistoryService.awaitUnfocusWriteCompletion()
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              delay(delayAutoUnfocusPlusProcessing) // Wait beyond TTL to ensure no auto-unfocus
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              it("THEN there should be exactly 1 pair (no additional auto-unfocus)") {
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id]!!

                // One FOCUS + UNFOCUS becomes 1 pair
                pairsForNote.shouldHaveSize(1)
                withClue("Focus timestamp should match") {
                  pairsForNote[0].focusTimestampMillis shouldBe focusTime
                }
                withClue("UNFOCUS timestamp should be the manual one, not an auto-unfocus") {
                  pairsForNote[0].unfocusTimestampMillis shouldBe unfocusTime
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
                    .withMinVisitHistoryThreshold(1.milliseconds)
                    .withAutoFocusTTLThreshold(autoUnfocusTTL),
              ),
          ),
      ),
  )
