package com.thorg.core.testutil

import com.asgard.core.out.impl.printlnToErrorOut
import com.asgard.core.testTools.out.ConsoleColor
import com.asgard.core.testTools.out.consoleOut
import com.asgard.testTools.TestEnvUtil
import com.asgard.testTools.awaitility.AsgardAwaitility
import com.thorg.core.testutil.WaitConstants.Companion.TIMEOUT_MINUTES_OVERRIDE_WHEN_DEBUGGING
import org.awaitility.Awaitility
import org.awaitility.core.ConditionFactory
import java.lang.Math.max
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class WaitConstants {
  companion object {
    const val DEFAULT_TIMEOUT_SECONDS = 10L
    const val DEFAULT_POLL_DELAY_MILLIS = 25L

    /** Minimum number of minutes the wait() function will wait when debugger is attached. */
    const val TIMEOUT_MINUTES_OVERRIDE_WHEN_DEBUGGING: Long = 20
  }
}

/**
 * @param pollDelayMillis milliseconds to wait between polls.
 * @param timeoutSeconds seconds to wait before a timeout. Note: when debugger
 *  is enabled (not necessarily attached) this value will be overridden to be at least
 *  [[WaitConstants.TIMEOUT_MINUTES_OVERRIDE_WHEN_DEBUGGING]].
 *
 *  Additionally, look at [[AsgardAwaitility]] for more flexible usages.
 *  */
fun wait(
  pollDelayMillis: Long = WaitConstants.DEFAULT_POLL_DELAY_MILLIS,
  timeoutSeconds: Long = WaitConstants.DEFAULT_TIMEOUT_SECONDS,
  waitDescription: String? = null,
  isDebugMode: Boolean = TestEnvUtil.isDebugMode,
): ConditionFactory {
  val actualTimeoutSeconds = getTimeoutSeconds(timeoutSeconds, isDebugMode)

  printlnToErrorOut(
    (waitDescription ?: "Waiting for condition.") + " (TimeoutSeconds=$actualTimeoutSeconds)",
  )

  return Awaitility
    .await()
    .atMost(actualTimeoutSeconds, TimeUnit.SECONDS)
    .pollDelay(pollDelayMillis, TimeUnit.MILLISECONDS)
}

/** If we are deeming the run as not under debug the duration is passed through.
 *
 *  However, we deem that we are running the test under debug we will override the
 *  timeout value to avoid timing out while waiting on breakpoints. */
fun getWaitTimeoutForTests(
  timeout: Duration,
  isDebugMode: Boolean = TestEnvUtil.isDebugMode,
): Duration {
  val actualTimeoutSeconds = getTimeoutSeconds(timeout.inWholeSeconds, isDebugMode)

  return actualTimeoutSeconds.seconds
}

fun getTimeoutSeconds(
  timeoutSeconds: Long,
  isDebugMode: Boolean,
): Long {
  if (isDebugMode) {
    // When tests are running under debugger (right now when debugging is
    // enabled without a debugger necessarily being hooked up)
    // We are automatically overriding test wait timeout so that
    // we don't run out of wait time while stepping through code.

    val overrideSeconds = max(TIMEOUT_MINUTES_OVERRIDE_WHEN_DEBUGGING * 60, timeoutSeconds)
    consoleOut().printlnColored(
      "Running in debug mode, overriding wait timeout to ${overrideSeconds / 60} minutes.",
      ConsoleColor.YELLOW,
    )
    return overrideSeconds
  } else {
    return timeoutSeconds
  }
}
