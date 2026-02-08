package com.asgard.testTools.awaitility

import com.asgard.testTools.awaitility.exception.AwaitilityConditionTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.awaitility.core.ConditionFactory
import org.awaitility.core.ConditionTimeoutException
import kotlin.time.Duration
import kotlin.time.toJavaDuration

/** Wrapper around [[org.awaitility.core.ConditionFactory]] this is the object that
 *  enables fluent API after using [[AsgardAwaitility.wait]]. Look at
 *  https://github.com/awaitility/awaitility for more information on use cases
 *  and usage.*/
data class AsgardConditionFactory(
  private val conditionFactory: ConditionFactory,
  private val onWaitFailure: (suspend () -> Unit)? = null,
) {
  fun atMost(duration: Duration): AsgardConditionFactory = AsgardConditionFactory(conditionFactory.atMost(duration.toJavaDuration()))

  fun pollDelay(duration: Duration): AsgardConditionFactory = AsgardConditionFactory(conditionFactory.pollDelay(duration.toJavaDuration()))

  /** This function will run when [[until]] fails. Note: if you do not use [[until]]
   *  then this block will not execute if awaitility times out. But if you aren't
   *  using `until` why are you even using [[AsgardAwaitility]]? Just use `delay` instead. */
  fun onUntilWaitFailure(onWaitFailureBlock: suspend () -> Unit): AsgardConditionFactory =
    AsgardConditionFactory(conditionFactory, onWaitFailureBlock)

  fun until(condition: () -> Boolean) {
    try {
      conditionFactory.until(condition)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      runBlocking {
        onWaitFailure?.invoke()
      }

      if (exc is ConditionTimeoutException) {
        throw AwaitilityConditionTimeoutException(
          "Awaitility timed out waiting for condition to be true",
          exc,
        )
      } else {
        throw exc
      }
    }
  }
}
