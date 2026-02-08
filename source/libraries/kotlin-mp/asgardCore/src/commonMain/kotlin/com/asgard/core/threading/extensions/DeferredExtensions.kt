package com.asgard.core.threading.extensions

import com.asgard.core.data.value.Val
import com.asgard.core.out.Out
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred

/**
 * Awaits the result of this Deferred, returning null if an exception occurs.
 *
 * Note: CancellationException is rethrown to maintain cooperative cancellation.
 *
 * @param out Logger for outputting information about exceptions
 * @param whatAreWeWaitingFor Optional description of what's being awaited for better logging
 * @return The result of the Deferred, or null if a non-cancellation exception occurs
 * @throws CancellationException if the coroutine is cancelled
 */
suspend fun <T> Deferred<T>.awaitCatching(
  out: Out,
  whatAreWeWaitingFor: String? = null,
): Result<T> {
  try {
    val rawResult = this.await()

    return Result.success(rawResult)
  } catch (cancelExc: CancellationException) {
    val sharedMsg = "awaitCatching__got-cancel-exception"
    val message =
      if (whatAreWeWaitingFor != null) {
        "${whatAreWeWaitingFor}__$sharedMsg"
      } else {
        sharedMsg
      }

    out.info(message, Val(cancelExc))

    // Why we handle cancellation differently by rethrowing it:
    // - [Cooperative Cancellation](http://www.glassthought.com/notes/3ha01u9931je002miy86vdo)
    // - [⚠️ Swallowing cancellation exception prevents cancellation ⚠️](http://www.glassthought.com/notes/7vedlavi7nxvpwyvshljbvm)
    throw cancelExc
  } catch (exc: Exception) {
    val message =
      if (whatAreWeWaitingFor != null) {
        "awaitCatching caught exception (while waiting for [$whatAreWeWaitingFor]), returning Result.failure"
      } else {
        "awaitCatching caught exception, returning Result.failure"
      }

    out.warn(message, Val(exc))

    return Result.failure(exc)
  }
}
