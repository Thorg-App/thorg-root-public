package com.asgard.core.threading.parallel

import kotlin.math.max
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.times

class TimeoutProvider {
  val coreCount: Int = Runtime.getRuntime().availableProcessors()

  fun getTimeoutForUpdatedOverwrite(fileCount: Int): Duration {
    val timePerFileOverwrite: Duration = 250.milliseconds
    val bufferTime = 1_000.milliseconds

    return calculate(fileCount, timePerFileOverwrite, bufferTime)
  }

  fun getTimeoutForParallelShallowParse(fileCount: Int): Duration {
    val timePerShallowParse: Duration = 250.milliseconds
    val bufferTime = 500.milliseconds


    return calculate(fileCount, timePerShallowParse, bufferTime)
  }

  /** 
   * Example:
   * - 1000 notes
   * - 10 cores
   * - 100ms timePerFile
   * - 500ms buffer
   *
   * 1000 / 10 = 100 * 100ms = 10,000ms + 500ms = 10,500ms */
  private fun calculate(
    fileCount: Int,
    timePerFile: Duration,
    bufferTime: Duration
  ): Duration {
    // Using max to ensure that if there core count is grater than file count we
    // still allocate time for at least one iteration and not just return buffer time.
    return (max(1, (fileCount / coreCount)) * timePerFile) + bufferTime
  }
}