package com.asgard.core.threading.awaitable

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.exception.surface.AsgardTimeoutException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/** Interface to expose await() method in a consistent format. */
interface Awaitable {
  companion object {
    val NO_OP: Awaitable = NoOpAwaitable()
  }

  /** NOT meant for public consumption use [await] method instead. */
  @Suppress("FunctionName")
  suspend fun _protectedAwait()

  /**
   * Optional override, which will be used if await needs to generate a failure message.
   *
   * This part of the string is what did we fail to wait for. */
  suspend fun protectedAwaitWhatDidWeFailToWaitForString(): (suspend () -> String)? = null

  /**
   * Returns true when successfully awaited,
   * false when timed out.
   *
   * Rethrows non-cancellation exception if they are thrown by await.*/
  suspend fun awaitOrFalse(timeout: Duration): Boolean =
    withTimeoutOrNull(timeout) {
      _protectedAwait()

      true
    } ?: false

  suspend fun await(timeout: Duration) {
    try {
      withTimeout(timeout) {
        _protectedAwait()
      }
    } catch (exc: TimeoutCancellationException) {
      throw AsgardTimeoutException(
        MessageWithValues(
          message = "Timed out after waiting for [$timeout] for [${whatWeWaitedFor()}]",
          Val(exc),
        ),
      )
    }
  }

  private suspend fun Awaitable.whatWeWaitedFor(): String = protectedAwaitWhatDidWeFailToWaitForString()?.invoke() ?: "unknown"
}

class NoOpAwaitable : Awaitable {
  override suspend fun _protectedAwait() {
    // No-op
  }
}
