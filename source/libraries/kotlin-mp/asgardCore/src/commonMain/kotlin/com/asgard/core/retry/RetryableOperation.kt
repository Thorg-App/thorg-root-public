package com.asgard.core.retry

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.util.time.RealTimeProvider
import com.asgard.core.util.time.TimeProvider
import kotlinx.coroutines.CancellationException

class RetryableOperation<T>(
  private val operation: suspend (T) -> Unit,
  private val out: Out,
  private val operationName: String = "operation",
  private val inputValType: ValType = ValType.OBJ_USER_SPECIFIC,
  private val retryDelayMs: Long = 100,
  private val timeProvider: TimeProvider = RealTimeProvider.INSTANCE,
) {
  suspend fun execute(input: T) {
    try {
      operation(input)
    } catch (e: CancellationException) {
      out.info("[$operationName] cancelled, not retrying") {
        listOf(
          Val(input, inputValType),
          Val(e),
        )
      }

      throw e
    } catch (e: Exception) {
      out.debug("[$operationName] failed, retrying once") {
        listOf(
          Val(input, inputValType),
          Val(e),
          Val(retryDelayMs, ValType.MILLIS_DELAY, "delay_before_retry"),
        )
      }

      timeProvider.delay(retryDelayMs)

      // Will throw if fails again, if it's cancellation exception it will also
      // be allowed to propagate.
      operation(input)
    }
  }
}
