package com.asgard.core.util.time

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Special type of [TimeMark] that is envisioned to be snapped right at the
 * start of main() entry point.
 *
 * Instantiate this object first thing when you get into main to get the most
 * accurate timing (besides Java start time)*/
interface MainStartTimeMark {
  fun elapsedSinceMainStart(): Duration

  fun elapsedSinceMainStartAsVal(description: String = "elapsed_since_main_start"): Val

  companion object {
    fun standard(): MainStartTimeMark = MainStartTimeMarkImpl()
  }
}

private class MainStartTimeMarkImpl : MainStartTimeMark {
  private val startMark = TimeSource.Monotonic.markNow()

  override fun elapsedSinceMainStart() = startMark.elapsedNow()

  override fun elapsedSinceMainStartAsVal(description: String): Val =
    Val(elapsedSinceMainStart().inWholeMilliseconds, ValType.METRIC_MILLIS, description)
}
