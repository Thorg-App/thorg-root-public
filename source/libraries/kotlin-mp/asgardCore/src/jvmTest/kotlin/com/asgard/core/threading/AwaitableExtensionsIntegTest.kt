package com.asgard.core.threading

import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.threading.awaitable.awaitAllInParallelShareTimeout
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

@OptIn(ExperimentalKotest::class)
class AwaitableExtensionsIntegTest :
  AsgardDescribeSpec({
    describe("GIVEN a list of Awaitable objects").config(isIntegTestEnabled()) {
      describe("WHEN using minimum delays") {
        val minDelayAwaitables =
          listOf(
            /**
             * First had these delays set to 1ms, but it failed at times on build box,
             * writing it off to the following:
             *
             * *O3-Mini-High*: Timer Resolution, On some build environments the JVM’s scheduler may not honor
             * very short delays (like 1ms) precisely. Often the actual sleep/delay can be rounded up significantly
             * (for example, to 15–50ms or more) due to system timer granularity or the OS’s scheduling policy.
             *
             * Hence, increased this to 50ms to avoid the issue.
             * */
            TestAwaitable(50.milliseconds),
            TestAwaitable(50.milliseconds),
            TestAwaitable(50.milliseconds),
          )

        it("THEN all awaitables complete successfully with minimal delay") {

          val timeout = 500.milliseconds
          val minDelay = 100.milliseconds

          val timePassed =
            measureTime {
              minDelayAwaitables.awaitAllInParallelShareTimeout(
                timeout = timeout,
                minDelay = minDelay,
              )
            }

          withClue("All awaitables should complete") {
            minDelayAwaitables.forEach { awaitable ->
              awaitable.isCompleted shouldBe true
            }
          }

          withClue("We should have waited at least the minimum delay") {
            timePassed shouldBeGreaterThan minDelay
          }

          withClue("We should have waited less than the timeout") {
            timePassed shouldBeLessThan timeout
          }
        }
      }

      describe("WHEN the list is empty") {
        it("THEN awaitAllShareTimeout completes immediately without exception") {
          val emptyList = emptyList<TestAwaitable>()

          // Should complete without throwing exception
          withTimeout(10.milliseconds) {
            emptyList.awaitAllInParallelShareTimeout(10.milliseconds)
          }
        }
      }

      describe("WHEN all awaitables complete within timeout") {
        val quickAwaitables =
          listOf(
            TestAwaitable(10.milliseconds),
            TestAwaitable(20.milliseconds),
            TestAwaitable(30.milliseconds),
          )

        it("THEN awaitAllShareTimeout completes all items successfully") {
          quickAwaitables.awaitAllInParallelShareTimeout(1.seconds)

          quickAwaitables.forEach { awaitable ->
            awaitable.isCompleted shouldBe true
          }
        }
      }

      describe("WHEN remaining time becomes negative") {
        val longAwaitables =
          listOf(
            TestAwaitable(50.milliseconds), // Will complete
            TestAwaitable(100.milliseconds), // Will complete
            TestAwaitable(550.milliseconds), // Will cause timeout
          )

        it("THEN throws AsgardTimeoutException") {
          shouldThrow<AsgardTimeoutException> {
            longAwaitables.awaitAllInParallelShareTimeout(500.milliseconds)
          }

          // Verify the first two awaitables completed but the third one didn't
          longAwaitables[0].isCompleted shouldBe true
          longAwaitables[1].isCompleted shouldBe true
          longAwaitables[2].isCompleted shouldBe false
        }
      }

      describe("WHEN an awaitable times out due to withTimeout") {
        val awaitables =
          listOf(
            TestAwaitable(10.milliseconds),
            TestAwaitable(1.seconds), // This will exceed the remaining time
            TestAwaitable(10.milliseconds),
          )

        it("THEN throws AsgardTimeoutException") {
          shouldThrow<AsgardTimeoutException> {
            awaitables.awaitAllInParallelShareTimeout(100.milliseconds)
          }
        }
      }

      describe("WHEN an awaitable throws a non-timeout exception") {
        val awaitables =
          listOf(
            TestAwaitable(10.milliseconds),
            TestAwaitable(150.milliseconds, shouldThrowError = true),
            TestAwaitable(1000.milliseconds),
          )

        it("THEN propagates the original exception") {
          val exception =
            shouldThrow<TestAwaitableException> {
              awaitables.awaitAllInParallelShareTimeout(1.seconds)
            }

          exception.message shouldBe "Test exception from awaitable"

          // Verify first awaitable completed, second threw exception, third never started
          awaitables[0].isCompleted shouldBe true
          awaitables[1].isCompleted shouldBe false // Failed with exception
          awaitables[2].isCompleted shouldBe false // Never started
        }
      }
    }
  }) {
  /**
   * A test implementation of [com.asgard.core.threading.awaitable.Awaitable] for testing purposes.
   */
  private class TestAwaitable(
    private val delayDuration: Duration,
    private val shouldThrowError: Boolean = false,
  ) : Awaitable {
    var isCompleted = false
      private set

    override suspend fun _protectedAwait() {
      delay(delayDuration)

      if (shouldThrowError) {
        throw TestAwaitableException("Test exception from awaitable")
      }

      isCompleted = true
    }
  }
}

private class TestAwaitableException(
  msg: String,
) : RuntimeException(msg)
