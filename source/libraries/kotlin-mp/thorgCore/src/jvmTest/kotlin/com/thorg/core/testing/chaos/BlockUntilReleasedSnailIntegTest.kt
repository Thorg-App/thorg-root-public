package com.thorg.core.testing.chaos

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testutil.TF
import com.thorg.testsetup.chaos.BlockUntilReleasedSnail
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThan
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlin.time.measureTimedValue

@OptIn(ExperimentalKotest::class)
class BlockUntilReleasedSnailIntegTest :
  AsgardDescribeSpec({

    describe("BlockUntilReleasedSnailIntegTest").config(isIntegTestEnabled()) {
      val chaosSnail =
        BlockUntilReleasedSnail.standard(
          listOf(ChaosSnail.InteractionPoint.SNAIL_SELF_TEST_CALL_1),
          outFactory = TF.outFactory,
        )

      it("[BlockUntilReleasedSnailIntegTest] - non block call should be immidiate") {
        val timePassed =
          measureTimedValue {
            chaosSnail.touchSnail(ChaosSnail.InteractionPoint.SNAIL_SELF_TEST_CALL_2)
          }

        timePassed.duration.inWholeMilliseconds shouldBeLessThan 5
      }

      it("Blocked call should block until released") {
        val waiter =
          async {
            chaosSnail.touchSnail(ChaosSnail.InteractionPoint.SNAIL_SELF_TEST_CALL_1)
          }
        val millisToWaitBeforeRelease: Long = 20

        val releaser =
          async {
            delay(millisToWaitBeforeRelease)
            chaosSnail.releaseInteractionPoint(ChaosSnail.InteractionPoint.SNAIL_SELF_TEST_CALL_1)
          }

        val timePassed =
          measureTimedValue {
            waiter.await()
          }

        timePassed.duration.inWholeMilliseconds shouldBeGreaterThanOrEqual millisToWaitBeforeRelease
      }
    }
  })
