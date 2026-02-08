package com.asgard.testTools.benchmarker

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import kotlinx.coroutines.CancellationException

/**
 * Provides simple benchmarking capabilities by running a given code block multiple times
 * and recording the execution time for each run.
 * Includes a configurable warm-up phase to allow for JIT compilation before measurements begin.
 */
@VibedIn(
  additionalInfo =
    "Ran original code through Gemini to find bugs, it had some concerns around " +
      "precision loss and mutating lists; Let it refactor the code. Fed through O3-mini-high for final review: 'I found no critical bugs that would cause incorrect behavior'-o3-mini-high",
  primaryModelUsed = LLMModel.Gemini_2_5,
)
object BenchMarkerJVM {
  /** Default number of warm-up iterations before measurements start. */
  const val DEFAULT_NUMBER_OF_WARMUP_ITERATIONS: Int = 1

  /** Default number of measurement iterations. */
  const val DEFAULT_NUMBER_OF_ITERATIONS: Int = 1000

  /**
   * Runs a benchmark on the provided [runnable] code block.
   *
   * Executes a warm-up phase (optional) followed by a measurement phase.
   * Records the nanosecond duration of each execution during the measurement phase.
   *
   * @param runnable The code block to benchmark. This lambda should represent the operation
   * whose performance you want to measure.
   * @param iterations The number of times to execute the [runnable] for measurement.
   * Must be positive. Defaults to [DEFAULT_NUMBER_OF_ITERATIONS].
   * @param warmupIterations The number of times to execute the [runnable] before starting
   * measurements, to allow for JIT compilation and stabilization.
   * Set to 0 to disable warm-up. Must be non-negative.
   * Defaults to [DEFAULT_NUMBER_OF_WARMUP_ITERATIONS].
   * @param logProgress If true, prints messages indicating the start/end of warm-up and measurement phases.
   * @return A [BenchmarkResult] instance containing the timing results (a list of nanosecond durations).
   * @throws IllegalArgumentException if [iterations] is not positive or [warmupIterations] is negative.
   * @throws RuntimeException if the [runnable] throws an exception during execution (warm-up or measurement).
   * The original exception is preserved as the cause.
   */
  @JvmOverloads
  suspend fun benchMark(
    iterations: Int = DEFAULT_NUMBER_OF_ITERATIONS,
    warmupIterations: Int = DEFAULT_NUMBER_OF_WARMUP_ITERATIONS,
    logProgress: Boolean = false,
    description: String? = null, // Added option to reduce noise
    shouldPrintlnDescription: Boolean = true, // Added optional description
    runnable: suspend () -> Unit, // Added option to control description printing (when its not null)
  ): BenchmarkResult {
    // --- Input Validation ---
    require(iterations > 0) { "Number of iterations must be positive (was $iterations)." }
    require(warmupIterations >= 0) { "Number of warmup iterations cannot be negative (was $warmupIterations)." }

    if (shouldPrintlnDescription && description != null) {
      println("Started [$description], going to run for [$iterations]...")
    }

    // --- Warm-up Phase ---
    if (warmupIterations > 0) {
      if (logProgress) println("BenchMarker: Running $warmupIterations warm-up iterations...")
      for (i in 0 until warmupIterations) {
        try {
          runnable()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          // Propagate exception, clearly indicating it occurred during warm-up
          throw RuntimeException(
            "Exception during benchmark warm-up phase (iteration ${i + 1}/$warmupIterations)",
            e, // Preserve original exception as cause
          )
        }
      }
      if (logProgress) println("BenchMarker: Warm-up complete.")
    }

    val nanosInSecond = 1_000_000_000

    // --- Measurement Phase ---
    val timesNano = mutableListOf<Long>() // Use mutable list locally to build results
    if (logProgress) println("BenchMarker: Running $iterations measurement iterations...")
    for (i in 0 until iterations) {
      try {
        val preStamp = System.nanoTime()
        runnable()
        // System.nanoTime() can theoretically wrap or decrease, though rare.
        // We only record non-negative durations.
        val takenNano = System.nanoTime() - preStamp

        if (takenNano > nanosInSecond) {
          println("Single run took ${takenNano / nanosInSecond}s, iteration ${i + 1}/$iterations.")
        }

        if (takenNano >= 0) {
          timesNano.add(takenNano)
        } else {
          // Optional: Log a warning if progress logging is enabled
          if (logProgress) {
            println("BenchMarker: Warning - negative duration ($takenNano ns) detected and skipped in iteration ${i + 1}.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // Propagate exception, clearly indicating it occurred during measurement
        throw RuntimeException(
          "Exception during benchmark measurement phase (iteration ${i + 1}/$iterations)",
          e, // Preserve original exception as cause
        )
      }
    }
    if (logProgress) println("BenchMarker: Measurements complete.")

    // Pass the collected times (as an immutable list) to BenchmarkResult
    return BenchmarkResult(timesNano.toList(), description) // Pass immutable copy and description
  }
}
