package com.asgard.testTools.describe_spec.util

import kotlin.reflect.KClass

// Note, made this into a static object to allow easy navigation to unit test.
// Go to test is not working well for free floating functions.
class TestRetrier {
  companion object {
    /**
     * Retries a suspend block up to a given number of attempts.
     *
     * This is a simple retry mechanism geared for tests. It only retries on exceptions that are explicitly
     * allowed via the [retryableExceptions] list. There is no exponential backoff or jitter.
     *
     * @param attempts Total number of attempts (first attempt plus retries). Must be >= 2.
     * @param retryableExceptions List of exception types on which a retry is allowed.
     * @param preTestBlock The block to execute before each test block. Exceptions from this
     *                     block are purposely NOT retried.
     * @param onRetryableFailure Invoked on a retryable failure when there are remaining attempts.
     * @param block The suspend block to execute which could be retried.
     * @throws Throwable the last encountered exception if all attempts fail or an exception not allowed for retry is encountered.
     *
     * @return The result of the block if successful.
     */
    suspend fun <T> retryForTest(
      attempts: Int,
      retryableExceptions: List<KClass<out Throwable>>,
      preTestBlock: suspend () -> Unit,
      onRetryableFailure: suspend (Throwable, Int) -> Unit,
      block: suspend () -> T,
    ): T {
      require(attempts >= 2) {
        "Number of attempts must be at least 2, otherwise no retries will occur. " +
          "The provided value represents the total maximum attempts, including the initial attempt."
      }

      var lastException: Throwable? = null
      for (attempt in 1..attempts) {
        preTestBlock()

        try {
          return block()
        } catch (exc: Throwable) {
          // Immediately propagate exceptions not included in retryableExceptions.
          if (retryableExceptions.none { it.isInstance(exc) }) {
            throw exc
          }

          lastException = exc

          // If retries remain, invoke the retry callback, and loop.
          if (attempt < attempts) {
            onRetryableFailure(exc, attempt)
          }
        }
      }

      // Exhausted all attempts; throw the last encountered exception.
      throw lastException!!
    }
  }
}
