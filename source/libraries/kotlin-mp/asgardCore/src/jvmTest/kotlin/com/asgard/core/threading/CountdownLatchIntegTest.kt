package com.asgard.core.threading

import com.asgard.core.threading.coordination.CountDownLatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalKotest::class)
class CountdownLatchIntegTest :
  AsgardDescribeSpec({
    val out = outFactory.getOutForClass(CountdownLatchIntegTest::class)

    describe("CountdownLatch integration").config(enabled = isIntegTestEnabled()) {

      it("should count down from (iterations * decrementThreadCount + 1) to 0") {
        runBlocking {

          val iterations = 2_000_000
          val decrementThreadCount = 5
          val countdownLatch = CountDownLatch((iterations * decrementThreadCount) + 1)

          // Create multiple threads that count down the latch
          val threads =
            (1..decrementThreadCount).map { idx ->
              thread(name = "background-thread-$idx") {
                runBlocking {
                  out.info("Thread $idx: Going to count down latch $iterations times")

                  repeat(iterations) {
                    countdownLatch.countDown()
                  }
                }
              }
            }

          var stampRightBeforeLastCountDown = null as Long?
          // Another thread that waits on the latch
          val thread3Waiter =
            thread(name = "background-waiter") {
              runBlocking {
                countdownLatch.await(10.seconds)

                val stampRightAfterAwait = System.currentTimeMillis()

                // Make sure that the await() waited till the last count-down has occurred
                stampRightAfterAwait shouldBeGreaterThanOrEqual stampRightBeforeLastCountDown!!
                // Make sure that await() was released right after the last count-down occurred
                stampRightAfterAwait - 10 shouldBeLessThan stampRightBeforeLastCountDown!!
              }
            }

          // Wait for all threads to finish counting down
          threads.forEach { it.join() }

          // We expect to have 1 remaining count (as we have added +1 to the initial count)
          countdownLatch.remaining() shouldBe 1

          // Timestamp right before the last count-down and perform the count-down.
          stampRightBeforeLastCountDown = System.currentTimeMillis()
          countdownLatch.countDown()

          // Make sure the waiter thread finishes and any assertions within it are executed.
          thread3Waiter.join()
        }
      }
    }
  })
