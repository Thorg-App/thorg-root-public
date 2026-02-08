package com.asgard.testTools.describe_spec.util

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class TestRetrierTest :
  DescribeSpec({

    /**
     * Unit tests for [[TestRetrier.retryForTest]].
     *
     * Tests cover:
     * - Invalid attempts (< 2).
     * - Successful execution on first attempt.
     * - Retry on allowed exception and subsequent success.
     * - Exhaustion of all retry attempts.
     * - Immediate failure on non-retryable exception.
     */
    describe("retryForTests") {

      it("throws IllegalArgumentException when attempts is less than 2") {
        // GIVEN a total attempts count less than 2
        val attempts = 1
        val preTestBlock: suspend () -> Unit = { /* no-op */ }
        val onRetryableFailure: suspend (Throwable, Int) -> Unit = { _, _ -> }
        val block: suspend () -> Int = { 42 }

        // WHEN calling retryForTests with invalid attempts
        // THEN IllegalArgumentException is thrown with a descriptive message
        val exception =
          shouldThrow<IllegalArgumentException> {
            TestRetrier.retryForTest(
              attempts = attempts,
              retryableExceptions = listOf(IllegalStateException::class),
              preTestBlock = preTestBlock,
              onRetryableFailure = onRetryableFailure,
              block = block,
            )
          }
        exception.message shouldBe
          "Number of attempts must be at least 2, otherwise no retries will occur. The provided value represents the total maximum attempts, including the initial attempt."
      }

      it("returns result on first attempt when block succeeds") {
        // GIVEN a block that returns successfully on the first try
        var preTestCount = 0
        var retryFailureCount = 0
        val attempts = 3

        val preTestBlock: suspend () -> Unit = { preTestCount++ }
        val onRetryableFailure: suspend (Throwable, Int) -> Unit = { _, _ -> retryFailureCount++ }
        val block: suspend () -> Int = { 42 }

        // WHEN executing the block via retryForTests
        val result =
          TestRetrier.retryForTest(
            attempts = attempts,
            retryableExceptions = listOf(IllegalStateException::class),
            preTestBlock = preTestBlock,
            onRetryableFailure = onRetryableFailure,
            block = block,
          )

        // THEN the block returns the expected result, preTestBlock is called only once,
        // and no retry callback is invoked.
        result shouldBe 42
        preTestCount shouldBe 1
        retryFailureCount shouldBe 0
      }

      it("retries on allowed exception and returns result on subsequent success") {
        // GIVEN a block that fails on the first attempt with a retryable exception,
        // and then succeeds on a subsequent attempt
        var preTestCount = 0
        var retryFailureCount = 0
        var attemptCount = 0
        val attempts = 3

        val preTestBlock: suspend () -> Unit = { preTestCount++ }
        val onRetryableFailure: suspend (Throwable, Int) -> Unit = { ex, attempt ->
          // WHEN a retryable failure occurs, then the onRetryableFailure callback is invoked
          retryFailureCount++
          attempt shouldBe 1 // expecting callback on first failure only
          ex.shouldBeInstanceOf<IllegalStateException>()
        }
        val block: suspend () -> Int = {
          attemptCount++
          if (attemptCount == 1) {
            throw IllegalStateException("first attempt failure")
          } else {
            42
          }
        }

        // WHEN executing the block via retryForTests
        val result =
          TestRetrier.retryForTest(
            attempts = attempts,
            retryableExceptions = listOf(IllegalStateException::class),
            preTestBlock = preTestBlock,
            onRetryableFailure = onRetryableFailure,
            block = block,
          )

        // THEN the block returns the expected result,
        // preTestBlock is invoked on both attempts,
        // and the retry callback is called exactly once.
        result shouldBe 42
        preTestCount shouldBe 2
        retryFailureCount shouldBe 1
      }

      it("exhausts attempts and throws last encountered exception when block always fails with retryable exception") {
        // GIVEN a block that always fails with a retryable exception
        var preTestCount = 0
        val retryFailureAttempts = mutableListOf<Int>()
        val attempts = 3

        val preTestBlock: suspend () -> Unit = { preTestCount++ }
        val onRetryableFailure: suspend (Throwable, Int) -> Unit = { _, attempt ->
          retryFailureAttempts.add(attempt)
        }
        val block: suspend () -> Int = {
          throw IllegalStateException("failure")
        }

        // WHEN executing the block via retryForTests
        // THEN after exhausting all attempts, the last exception is thrown.
        val exception =
          shouldThrow<IllegalStateException> {
            TestRetrier.retryForTest(
              attempts = attempts,
              retryableExceptions = listOf(IllegalStateException::class),
              preTestBlock = preTestBlock,
              onRetryableFailure = onRetryableFailure,
              block = block,
            )
          }
        exception.message shouldBe "failure"

        // Assert that preTestBlock was executed on every attempt
        preTestCount shouldBe attempts
        // Assert that onRetryableFailure was called only on attempts that had a subsequent retry.
        retryFailureAttempts.size shouldBe (attempts - 1)
        retryFailureAttempts shouldBe listOf(1, 2)
      }

      it("does not retry on non-retryable exception and throws immediately") {
        // GIVEN a block that fails with an exception that is not allowed for retry
        var preTestCount = 0
        var retryFailureCount = 0
        val attempts = 3

        val preTestBlock: suspend () -> Unit = { preTestCount++ }
        val onRetryableFailure: suspend (Throwable, Int) -> Unit = { _, _ -> retryFailureCount++ }
        val block: suspend () -> Int = {
          throw IllegalArgumentException("non-retryable")
        }

        // WHEN executing the block via retryForTests
        // THEN the non-retryable exception is thrown immediately without any retry.
        val exception =
          shouldThrow<IllegalArgumentException> {
            TestRetrier.retryForTest(
              attempts = attempts,
              // Only IllegalStateException is allowed for retry.
              retryableExceptions = listOf(IllegalStateException::class),
              preTestBlock = preTestBlock,
              onRetryableFailure = onRetryableFailure,
              block = block,
            )
          }
        exception.message shouldBe "non-retryable"

        // Assert that the preTestBlock was executed only once (i.e. only the initial attempt)
        preTestCount shouldBe 1
        // Assert that the onRetryableFailure callback was never invoked.
        retryFailureCount shouldBe 0
      }
    }
  })
