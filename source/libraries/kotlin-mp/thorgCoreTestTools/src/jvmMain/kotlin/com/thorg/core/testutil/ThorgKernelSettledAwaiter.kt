package com.thorg.core.testutil

import com.asgard.core.extensions.isGreaterThanZero
import com.asgard.core.threading.awaitable.Awaitable
import com.thorg.core.kernel.ThorgKernel
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Adds min delay to account for
 * [There is delay between file modification and event notification](thorg://notes/oupaxlyt0va98romyo9vfcf)
 * Then awaits when [[ThorgKernel]] reaches [[ThorgKernel.awaitZeroOutstandingEventsNoMinDelay]]
 *  */
interface ThorgKernelSettledAwaiter : Awaitable {
  companion object {
    fun standard(
      thorgKernel: ThorgKernel,
      delayDurationPriorToSettleCheck: Duration,
    ): ThorgKernelSettledAwaiter =
      ThorgKernelSettledAwaiterImpl(
        delayDurationPriorToSettleCheck,
        thorgKernel,
      )
  }
}

private class ThorgKernelSettledAwaiterImpl(
  private val delayDurationPriorToSettleCheck: Duration,
  private val thorgKernel: ThorgKernel,
) : ThorgKernelSettledAwaiter {
  override suspend fun _protectedAwait() {
    if (delayDurationPriorToSettleCheck.isGreaterThanZero()) {
      delay(delayDurationPriorToSettleCheck)
    }

    thorgKernel.awaitZeroOutstandingEventsNoMinDelay(timeout = 30.seconds)
  }
}
