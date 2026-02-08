package com.thorg.core.visitHistory.integ.visitHistoryService.protectionFrom.outOfOrder

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.EventEnqueuerHelper
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlin.time.Duration

@Suppress("ClassName")
@OptIn(ExperimentalKotest::class)
class VisitHistory_DropOutOfOrderUnfocus_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_DropOutOfOrderUnfocus_IntegTest::class)
      describe(VisitHistory_DropOutOfOrderUnfocus_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        val note1 = kernel.createNewNote("note-1")
        val note2 = kernel.createNewNote("note-2")
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        val helper = EventEnqueuerHelper.forKernel(kernel)

        describe("GIVEN 2 valid notes") {

          describe("WHEN we have note1 in focus") {
            val focusNote1 = helper.enqueue_FOCUS(note1)

            describe("WHEN we receive out of order UNFOCUS for note2") {
              helper.enqueue_UNFOCUS_noAwait(note2)

              describe("AND finally enqueue a valid UNFOCUS for note1") {
                val unfocusNote1 = helper.enqueue_UNFOCUS_withAwait(note1)

                it("THEN the out of order UNFOCUS for note2 should be dropped, leaving only 1 valid pair for note1") {
                  kernel.awaitZeroOutstandingEventsWithoutDelay()

                  val bundle =
                    kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())

                  val pairsForNote1 = bundle.pairsForNote[note1.id] ?: emptyList()
                  val pairsForNote2 = bundle.pairsForNote[note2.id] ?: emptyList()

                  // Now we store pairs directly, so one FOCUS+UNFOCUS becomes one pair
                  pairsForNote1.shouldHaveSize(1)
                  pairsForNote2.shouldHaveSize(0)

                  pairsForNote1[0].focusTimestampMillis shouldBe focusNote1
                  pairsForNote1[0].unfocusTimestampMillis shouldBe unfocusNote1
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
                    .withMinVisitHistoryThreshold(Duration.ZERO),
              ),
          ),
      ),
  )
