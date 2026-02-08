package com.asgard.core.threading.coordination

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.threading.awaitable.AwaitableBoolean

/**
 * [FlagLatch](thorg://notes/povqsm2l8xp7fyxjm3ojbur)
 *
 * A thread-safe boolean flag that supports suspending until the flag becomes true.
 *
 * This instance is re-usable.
 * - WHEN value is false await will block.
 * - WHEN value is true await will let go.
 *
 * #### Implementation notes
 * [ThreadSafe]: Internally uses [CountingLatch] with inverted representation (true=0, false=1)
 * to align with [CountingLatch.awaitZeroedOut] semantics.
 *
 * @param initialState The initial boolean state of the flag. Defaults to false.
 */
@AnchorPoint("anchor_point.Bxib9jr8pa3mpshd7gd1Y8h2.E")
@ThreadSafe
class FlagLatch(
  initialState: Boolean = false,
) : AwaitableBoolean() {
  companion object {
    /**
     * The MAIN reason why we represent TRUE as 0 is because:
     *  [CountingLatch] has [CountingLatch.awaitZeroedOut] method so for
     *  us to wait until flag is true it much more aligns to represent
     *  TRUE as zero internally in this class.
     *
     *  Side note: this also aligns with how Shell treats return codes.
     *  */
    private const val TRUE_NUM: Long = 0
    private const val FALSE_NUM: Long = 1
  }

  /**
   * Backing implementation, we offload the smarts of performing actual
   * awaiting based on the value to this class. */
  private val countingLatch =
    CountingLatch(
      convertBooleanToLong(initialState),
    )

  private fun convertBooleanToLong(boolVal: Boolean): Long =
    when (boolVal) {
      true -> TRUE_NUM
      false -> FALSE_NUM
    }

  private fun convertLongToBoolean(longVal: Long): Boolean =
    when (longVal) {
      TRUE_NUM -> true
      FALSE_NUM -> false
      else -> throw IllegalStateException("Unexpected internal value [$longVal] in FlagLatch.")
    }

  override suspend fun awaitForTrue() {
    countingLatch.awaitZeroedOut()
  }

  override suspend fun getValue(): Boolean = convertLongToBoolean(countingLatch.getPendingCount())

  override suspend fun setValue(value: Boolean) {
    countingLatch.setCount(convertBooleanToLong(value))
  }
}
