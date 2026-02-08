package com.asgard.core.threading.coordination

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.threading.awaitable.Awaitable
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [CountingLatch](thorg://notes/jhdd3jcctktsh63i1e7yc7z)
 *
 * A re-usable latch that tracks the number of outstanding operations.
 *
 * Allow multiple co-routines to await on this latch UNTIL it reaches 0.
 *
 * Example usage:
 * ```
 * val latch = ResettableLatch()
 *
 * // Starting an operation:
 * latch.increment()
 * launch {
 *     try {
 *         // ... perform operation ...
 *     } finally {
 *         latch.decrement()
 *     }
 * }
 *
 * // Suspend until all operations are complete:
 * latch.awaitSettled()
 * ```
 */
@AnchorPoint("anchor_point.hVO5NQQRwSXjqnrjKEMWvvTf.E")
@ThreadSafe
class CountingLatch(
  private var counter: Long = 0L,
) : Awaitable {
  private val mutex = Mutex()

  /**
   * Since all the modifications of counter are protected by Mutex, we
   * don't need to use atomic here. */
  private var currentDeferred = CompletableDeferred<Unit>()

  /**
   * Returns whether the latch is currently settled (no pending operations).
   */
  fun isZeroedOut(): Boolean = counter == 0L

  fun isNotZeroedOut(): Boolean = isZeroedOut().not()

  /**
   * Signals that an operation has started.
   *
   * If the latch was idle (i.e. no operations in progress), it reinitializes the
   * deferred signal for the new batch.
   */
  suspend fun increment() {
    mutex.withLock {
      incrementUnsynced()
    }
  }

  private fun incrementUnsynced() {
    if (counter == 0L) {
      currentDeferred = CompletableDeferred()
    }
    counter++
  }

  /**
   * Signals that an operation has completed.
   *
   * If this call results in the counter reaching zero, the current deferred is completed,
   * unblocking any coroutines waiting in [awaitZeroedOut]. Throws an [IllegalStateException]
   * if no operations are pending.
   */
  suspend fun decrement(decrementAmount: Long = 1L) {
    mutex.withLock {
      decrementUnsynced(decrementAmount)
    }
  }

  private fun decrementUnsynced(decrementAmount: Long) {
    if (counter <= 0) {
      throw IllegalStateException("No pending operations to decrement")
    }
    counter -= decrementAmount

    if (counter <= 0L) {
      currentDeferred.complete(Unit)
    }

    if (counter < 0) {
      throw IllegalStateException("Counter should not be negative")
    }
  }

  /**
   * Suspends until the latch is in a settled state/zeroed out (i.e., there are no pending operations).
   *
   * Note: If new operations start after this check, they won't be awaited by the current call.
   */
  suspend fun awaitZeroedOut() {
    val deferred =
      mutex.withLock {
        if (counter == 0L) {
          // We don't need to wait if the counter is already zero.
          // Hence, we will return right away.
          return@awaitZeroedOut
        }
        currentDeferred
      }

    deferred.await()
  }

  /**
   * Gets the current count of pending operations.
   */
  fun getPendingCount(): Long = counter

  suspend fun setCount(newCount: Long) {
    mutex.withLock {
      // Un-optimized but simple from perspective of leaning on existing code
      // in respect to dealing with proper implementation of completable future.
      if (newCount > counter) {
        while (newCount > counter) {
          incrementUnsynced()
        }
      }
      if (newCount < counter) {
        while (newCount < counter) {
          decrementUnsynced(1)
        }
      }
    }
  }

  override suspend fun _protectedAwait() {
    awaitZeroedOut()
  }
}
