package com.asgard.core.threading

import com.asgard.core.threading.coordination.CountingLatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.*
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val semiImmediateTimeout = 5.milliseconds
private val shortTimeout = 50.milliseconds

@OptIn(ExperimentalKotest::class)
class ReusableLatchIntegTest :
  AsgardDescribeSpec({
    describe("ResettableLatchIntegTest").config(enabledIf = { isIntegTestEnabled() }) {

      val out = outFactory.getOutForClass(ReusableLatchIntegTest::class)
      it("should count down from (iterations * decrementThreadCount + 1) to 0") {
        runBlocking {

          val iterations = 100_000
          val decrementThreadCount = 4L
          val countingLatch =
            CountingLatch(
              (iterations * decrementThreadCount) + 1,
            )

          // Create multiple threads that count down the latch
          val threads =
            (1..decrementThreadCount).map { idx ->
              thread(name = "background-thread-$idx") {
                runBlocking {
                  out.info("Thread $idx: Going to count down latch $iterations times")

                  repeat(iterations) {
                    countingLatch.decrement()
                  }
                }
              }
            }

          var stampRightBeforeLastCountDown = null as Long?
          // Another thread that waits on the latch
          val thread3Waiter =
            thread(name = "background-waiter") {
              runBlocking {
                countingLatch.await(10.seconds)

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
          countingLatch.getPendingCount() shouldBe 1

          // Timestamp right before the last count-down and perform the count-down.
          stampRightBeforeLastCountDown = System.currentTimeMillis()
          countingLatch.decrement()

          // Make sure the waiter thread finishes and any assertions within it are executed.
          thread3Waiter.join()
        }
      }

      describe("GIVEN a brand new latch") {
        val latch = CountingLatch()

        it("THEN it should be settled") {
          latch.isZeroedOut() shouldBe true
        }

        it("THEN awaiting should be instant") {
          latch.awaitingShouldBeInstant()
        }
      }

      describe("WHEN we increment it to 1") {
        val latch = CountingLatch()

        latch.increment()

        it("THEN it should not be settled") {
          latch.isZeroedOut() shouldBe false
        }

        it("THEN awaiting should timeout") {
          latch.awaitingShouldTimeout()
        }

        describe("AND decrement it") {
          latch.decrement()

          it("THEN it should be settled") {
            latch.isZeroedOut() shouldBe true
          }

          it("THEN awaiting should be instant") {
            latch.awaitingShouldBeInstant()
          }
        }
      }

      describe("WHEN latch is 1") {
        val latch = CountingLatch()
        latch.increment()

        it("Start awaiting (1), increment it (2), decrement it (1) (check that still waiting), decrement it -> should be settled") {
          val job1Result = "done-waiting-1"

          val job1 =
            async {
              latch.awaitZeroedOut()

              job1Result
            }

          latch.increment()
          latch.decrement()
          delay(1)

          job1.isActive shouldBe true
          latch.isZeroedOut() shouldBe false

          latch.decrement()
          delay(1)
          job1.isActive shouldBe false

          job1.await() shouldBe job1Result

          latch.isZeroedOut() shouldBe true
        }
      }

      describe("GIVEN a latch with error conditions") {
        val latch = CountingLatch()

        it("WHEN decrementing a settled latch THEN should throw IllegalStateException") {
          val exception =
            shouldThrow<IllegalStateException> {
              latch.decrement()
            }

          exception.message shouldBe "No pending operations to decrement"
        }
      }

      describe("GIVEN a latch with multiple operations") {
        val latch = CountingLatch()

        it("WHEN checking pending count THEN should reflect correct values") {
          latch.getPendingCount() shouldBe 0

          latch.increment()
          latch.getPendingCount() shouldBe 1

          latch.increment()
          latch.getPendingCount() shouldBe 2

          latch.decrement()
          latch.getPendingCount() shouldBe 1

          latch.decrement()
          latch.getPendingCount() shouldBe 0
        }
      }

      describe("GIVEN a latch with multiple awaiters") {
        val latch = CountingLatch()

        it("WHEN multiple coroutines await the same latch THEN all should complete when latch settles") {
          // Make latch unsettled
          latch.increment()

          // Create multiple awaiters
          val job1 =
            async {
              latch.awaitZeroedOut()
              "job1-completed"
            }
          val job2 =
            async {
              latch.awaitZeroedOut()
              "job2-completed"
            }
          val job3 =
            async {
              latch.awaitZeroedOut()
              "job3-completed"
            }

          // Verify jobs are still active (waiting)
          delay(shortTimeout)
          job1.isActive shouldBe true
          job2.isActive shouldBe true
          job3.isActive shouldBe true

          // Settle the latch
          latch.decrement()

          // All jobs should complete
          val results = awaitAll(job1, job2, job3)
          results shouldBe listOf("job1-completed", "job2-completed", "job3-completed")
        }
      }

      describe("GIVEN a latch that becomes settled and is then reused") {
        val latch = CountingLatch()

        it("WHEN reusing after settling THEN should create new deferred for next batch") {
          // First batch of operations
          latch.increment()
          val firstBatchJob =
            async {
              latch.awaitZeroedOut()
              "first-batch"
            }

          latch.decrement() // Settle the latch
          firstBatchJob.await() shouldBe "first-batch"
          latch.isZeroedOut() shouldBe true

          // Start second batch
          latch.increment()
          latch.isZeroedOut() shouldBe false

          val secondBatchJob =
            async {
              latch.awaitZeroedOut()
              "second-batch"
            }

          delay(shortTimeout)
          secondBatchJob.isActive shouldBe true

          latch.decrement() // Settle again
          secondBatchJob.await() shouldBe "second-batch"
          latch.isZeroedOut() shouldBe true
        }
      }

      describe("GIVEN a latch used in concurrent environment") {
        val latch = CountingLatch()

        it("WHEN many increments and decrements occur concurrently THEN should maintain correct state") {
          val operationCount = 100
          val startBarrier = CountingLatch()

          // Make barrier unsettled to prevent operations from starting too early
          startBarrier.increment()

          // Create tasks that will increment and decrement
          val incrementJobs =
            List(operationCount) { taskId ->
              launch {
                // Wait for the start signal
                startBarrier.awaitZeroedOut()

                latch.increment()
                delay(1) // Small delay to increase concurrency chances
                latch.decrement()
              }
            }

          // Release the barrier to let all operations start concurrently
          startBarrier.decrement()

          // Wait for all operations to complete
          incrementJobs.forEach { it.join() }

          // Verify final state
          latch.isZeroedOut() shouldBe true
          latch.getPendingCount() shouldBe 0
        }
      }

      describe("GIVEN a latch with a nested operation pattern") {
        val latch = CountingLatch()

        it("WHEN operations are nested (increment twice, then decrement twice) THEN should work correctly") {
          latch.increment()
          latch.increment()

          val job =
            async {
              latch.awaitZeroedOut()
              "nested-complete"
            }

          delay(shortTimeout)
          job.isActive shouldBe true

          // First decrement shouldn't settle
          latch.decrement()
          delay(shortTimeout)
          job.isActive shouldBe true
          latch.isZeroedOut() shouldBe false
          latch.getPendingCount() shouldBe 1

          // Second decrement should settle
          latch.decrement()
          job.await() shouldBe "nested-complete"
          latch.isZeroedOut() shouldBe true
          latch.getPendingCount() shouldBe 0
        }
      }
    }
  })

private suspend fun CountingLatch.awaitingShouldTimeout() {
  val latch = this

  shouldThrow<TimeoutCancellationException> {
    withTimeout(semiImmediateTimeout) {
      latch.awaitZeroedOut()
    }
  }
}

private suspend fun CountingLatch.awaitingShouldBeInstant() {
  withTimeout(semiImmediateTimeout) {
    awaitZeroedOut()
  }
}
