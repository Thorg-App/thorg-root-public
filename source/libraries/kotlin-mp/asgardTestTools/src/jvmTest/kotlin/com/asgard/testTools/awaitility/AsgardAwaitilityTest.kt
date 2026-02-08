package com.asgard.testTools.awaitility

import com.asgard.testTools.awaitility.exception.AwaitilityConditionTimeoutException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import kotlin.time.Duration.Companion.milliseconds

class AsgardAwaitilityTest :
  AsgardDescribeSpec({

    describe("AsgardAwaitilityTest") {
      it("[AsgardAwaitilityTest] - 1") {
        shouldThrow<AwaitilityConditionTimeoutException> {
          AsgardAwaitility
            .wait()
            .pollDelay(0.milliseconds)
            .atMost(1.milliseconds)
            .until { false }
        }
      }
    }
  })
