package com.asgard.core.testTools.threading.awaitility

import com.asgard.testTools.awaitility.AsgardAwaitility
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration.Companion.milliseconds

class AsgardConditionFactoryTest :
  AsgardDescribeSpec({
    describe("onUntilWaitFailure") {
      it("should run the block when until fails") {
        var blockRan = false

        try {
          AsgardAwaitility
            .wait()
            .pollDelay(10.milliseconds)
            .atMost(15.milliseconds)
            .onUntilWaitFailure { blockRan = true }
            .until { false }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          // we expect this to fail
        }

        blockRan shouldBe true
      }
    }
  })
