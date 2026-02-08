package com.asgard.core.util.time

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A simple, multiplatform stopwatch that supports multiple start/stop cycles.
 *
 * This class accumulates elapsed time between start and stop calls.
 * It follows immutability where possible and accepts a [TimeSource] dependency for easier testing.
 *
 * Usage example:
 * ```
 * val stopwatch = Stopwatch()
 * stopwatch.start()
 * // ... perform operations ...
 * stopwatch.stop()
 * println("Elapsed time: ${stopwatch.elapsed()}")
 * ```
 */
class Stopwatch(
  private val timeSource: TimeSource = TimeSource.Monotonic,
) {
  // Accumulated elapsed time across all start/stop cycles.
  private var accumulated: Duration = ZERO

  // Represents the current running interval. Null if the stopwatch is not running.
  private var mark: TimeMark? = null

  /**
   * Indicates whether the stopwatch is currently running.
   */
  val isRunning: Boolean
    get() = mark != null

  /**
   * Starts the stopwatch.
   *
   * If already running, this call is idempotent.
   */
  fun start(): Stopwatch {
    if (!isRunning) {
      mark = timeSource.markNow()
    }

    return this
  }

  /**
   * Stops the stopwatch.
   *
   * If not running, this call is idempotent.
   * The elapsed time since the last start is added to the accumulated total.
   */
  fun stop(): Stopwatch {
    mark?.let {
      accumulated += it.elapsedNow()
      mark = null
    }
    return this
  }

  /**
   * Resets the stopwatch to its initial state.
   *
   * After reset, the elapsed time is zero and the stopwatch is not running.
   */
  fun reset(): Stopwatch {
    accumulated = ZERO
    mark = null

    return this
  }

  /**
   * Returns the total elapsed time as a [Duration].
   *
   * This includes the accumulated time and any time elapsed in the current running interval.
   */
  fun elapsed(): Duration = accumulated + (mark?.elapsedNow() ?: ZERO)

  fun elapsedMillis(): Long = elapsed().inWholeMilliseconds

  fun elapsedVal(description: String): Val = Val(elapsedMillis(), ValType.METRIC_MILLIS, description)

  companion object {
    fun standardStarted() = Stopwatch().start()
  }
}
