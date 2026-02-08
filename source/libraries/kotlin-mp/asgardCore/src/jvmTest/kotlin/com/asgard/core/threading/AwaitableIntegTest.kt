package com.asgard.core.threading

import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.threading.coordination.CountDownLatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class AwaitableIntegTest :
  AsgardDescribeSpec({
    describe("AwaitableIntegTest").config(isIntegTestEnabled()) {
      describe("await with timeout") {

        it("should suspend until countdown reaches zero within the timeout") {
          val latch = CountDownLatch(initialCount = 3)
          launch {
            repeat(3) {
              delay(50.milliseconds)
              latch.countDown()
            }
          }
          latch.await(1.seconds)

          latch.remaining() shouldBe 0
        }

        it("should throw AsgardTimeoutException if timeout is exceeded") {
          val latch = CountDownLatch(initialCount = 1)

          shouldThrow<AsgardTimeoutException> {
            latch.await(100.milliseconds)
          }

          withClue("Latch should remain as it was") {
            latch.remaining() shouldBe 1
          }
        }
      }
    }
  })
