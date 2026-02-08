@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.util

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class TimeSpacedOrNoOpExecutor(
  duration: Duration,
) {
  private val intervalMillis = duration.inWholeMilliseconds

  private var lastExecutionTime: Instant? = null

  /**
   * Executes the given [action] if the required [intervalMillis] has passed since the last execution.
   * Otherwise, it skips the execution.
   *
   * Main use case is when we want to print something in tests while waiting for some
   * condition to be met.
   */
  suspend fun executeIfTimePassed(action: suspend () -> Unit) {
    val currentTime = Clock.System.now()

    if (lastExecutionTime == null || currentTime.toEpochMilliseconds() - lastExecutionTime!!.toEpochMilliseconds() >= intervalMillis) {
      action()
      lastExecutionTime = currentTime
    }
  }
}
