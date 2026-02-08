package com.asgard.core.threading.awaitable

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.threading.parallel.runInParallelRethrowsFirstException
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlin.time.Duration

/**
 * Extension method that awaits all items in a list of [Awaitable] objects sequentially,
 * with a shared timeout applied across all operations.
 *
 * The timeout is shared across all await operations rather than each awaitable getting
 * its own individual timeout duration. This ensures the total time spent waiting will
 * not exceed the specified timeout, regardless of the number of awaitables.
 *
 * When [minDelay] is specified (non-zero), the function will ensure at least that much time
 * passes before checking awaitables, which is useful for scenarios like file system events
 * where we need to allow time for events to propagate to the event system before checking if
 * processing is complete.
 *
 * @param timeout The maximum combined duration to wait for all operations to complete
 * @param minDelay Minimum time to wait before checking awaitables, defaults to zero
 * @param whatWeWereWaitingForMsgGenerator A suspend function that generates a descriptive message
 *        about what was being awaited when a timeout occurs
 * @throws AsgardTimeoutException with a descriptive message if the operation times out
 * @throws Exception if any of the [Awaitable] operations throws an exception
 * @throws IllegalArgumentException if [timeout] is not greater than [minDelay] when [minDelay] is non-zero
 *
 * @return The remaining timeout duration after all awaitable operations have completed
 */
suspend fun List<Awaitable>.awaitAllInParallelShareTimeout(
  timeout: Duration,
  minDelay: Duration = Duration.ZERO,
  whatWeWereWaitingForMsgGenerator: suspend () -> String = { "all_awaitable_items" },
) {
  require(timeout > minDelay) { "Timeout must be greater than minDelay" }

  if (minDelay > Duration.ZERO) {
    // First, ensure we wait at least minDelay
    delay(minDelay)

    // Calculate remaining timeout after minimum delay
    val timeoutLeft = timeout - minDelay

    // Now wait for all awaitable with the remaining timeout
    awaitAllInParallelShareTimeoutImpl(timeoutLeft, whatWeWereWaitingForMsgGenerator)
  } else {
    awaitAllInParallelShareTimeoutImpl(timeout, whatWeWereWaitingForMsgGenerator)
  }
}

// TODO: look into refactoring of this into using `awaitAll`
private suspend fun List<Awaitable>.awaitAllInParallelShareTimeoutImpl(
  timeout: Duration,
  whatWeWereWaitingForMsgGenerator: suspend () -> String,
) {
  if (timeout <= Duration.ZERO) {
    throw AsgardTimeoutException(MessageWithValues("timed_out on entry"))
  }

  val completedCount = atomic(0)

  try {
    this
      .map { awaitable ->
        suspend {
          awaitable._protectedAwait()
          completedCount.incrementAndGet()
        }
      }.runInParallelRethrowsFirstException(timeout)
  } catch (cancelExc: CancellationException) {
    if (cancelExc is TimeoutCancellationException) {
      // AsgardTimeoutException is also CancellationException
      throw AsgardTimeoutException(
        MessageWithValues(
          message = "Timed out after waiting for [$timeout] for [${whatWeWereWaitingForMsgGenerator()}]",
          Val(this.size, ValType.COUNT, description = "number_of_awaitable_items"),
          Val(completedCount.value, ValType.COUNT, description = "number_of_completed_items"),
          Val(this.size - completedCount.value, ValType.COUNT, description = "number_of_remaining_items"),
          Val(cancelExc),
        ),
      )
    } else {
      throw cancelExc
    }
  } catch (exc: Exception) {
    throw exc
  }
}
