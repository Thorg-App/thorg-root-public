package com.asgard.core.threading.coordination

import com.asgard.core.annotation.SingleUse
import com.asgard.core.threading.awaitable.Awaitable
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.updateAndGet
import kotlinx.coroutines.CompletableDeferred
import kotlin.time.Duration

/**
 * Threading construct to count down something in a thread safe way.
 * Allowing to await() to wait for all counting down to have happened.
 *
 * Once the count-down has reached 0 further count-downs are no-ops.
 *
 * This is a single use object, once the count-down has reached 0, it cannot be reused.
 * If you need to reusable latch (non-single use) see [[CountingLatch]].
 *
 * To see it in action in sandbox environment refer to
 * [CountdownLatch](http://www.glassthought.com/notes/h9cg3rm9cpfwwftztux5btb)
 *
 * Note naming is based off java's [CountDownLatch](https://docs.oracle.com/javase/8/docs/api/java/util/concurrent/CountDownLatch.html)
 * */
@SingleUse("Once the count-down has reached 0, it cannot be reused.")
class CountDownLatch(
  initialCount: Int,
  private val additionalMsgWhatDidWeFailToWaitForString: (suspend () -> String)? = null,
) : Awaitable {
  // Validate input
  init {
    require(initialCount >= 0) {
      "Count must be non-negative, but was $initialCount"
    }
  }

  // Atomic integer to track remaining count
  private val remaining = atomic(initialCount)

  // CompletableDeferred that completes when count hits zero
  private val latchCompletion = CompletableDeferred<Unit>()

  override suspend fun await(timeout: Duration) {
    super.await(timeout)
  }

  override suspend fun protectedAwaitWhatDidWeFailToWaitForString(): (suspend () -> String) =
    {
      val regularMsg = "CountDownLatch remaining: [${remaining.value}]"

      if (additionalMsgWhatDidWeFailToWaitForString != null) {
        regularMsg + " " + additionalMsgWhatDidWeFailToWaitForString.invoke()
      } else {
        regularMsg
      }
    }

  /**
   * Decrements the internal counter. If counter reaches zero, this completes the [latchCompletion].
   *
   * Calls beyond the point where count is already zero have no effect.
   */
  fun countDown() {
    /**
     * Atomically decrements the remaining counter by 1, but never below zero.
     *
     * Under the hood, `updateAndGet` uses a compare-and-set (CAS) loop:
     * 1. It reads the current value of [remaining].
     * 2. It applies the `if (current > 0) current - 1 else current` update function.
     * 3. It attempts to set the [remaining] value to this new result via CAS.
     *    - If another thread/coroutine updated [remaining] in between steps (1) and (3),
     *      the CAS fails, and `updateAndGet` automatically retries with the fresh value.
     *
     * By retrying until a single successful CAS occurs, collisions among multiple
     * parallel threads or coroutines are safely resolved. Each call will correctly
     * decrement the counter exactly once if it’s above zero, and do nothing if it’s
     * already zero—preventing the counter from ever going negative or missing
     * decrements due to concurrency.
     */
    val updatedCount =
      remaining.updateAndGet { current ->
        if (current > 0) current - 1 else current
      }

    // If we just hit zero, fulfill the latch
    if (updatedCount == 0) {
      latchCompletion.complete(Unit)
    }
  }

  /**
   * Suspends until the latch has counted down to zero.
   *
   * If the latch is already at zero, this returns immediately.
   */
  override suspend fun _protectedAwait() {
    latchCompletion.await()
  }

  fun remaining(): Int = remaining.value
}
