package com.asgard.testTools.benchmarker

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.out.impl.console.impl.Color // Import for color printing
import com.asgard.core.out.impl.console.impl.ConsoleOutputUtil // Import for console output companion object
import java.text.DecimalFormat
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Holds and formats the results of a benchmark run performed by [BenchMarkerJVM].
 *
 * Calculates various statistics like min, max, total time, and percentiles (P50, P90, P95, P99)
 * based on a list of execution times in nanoseconds. The calculations are performed on the
 * nanosecond values to preserve precision.
 *
 * Provides:
 * - A formatted `toString()` representation of the results, automatically
 * scaling the units (ns, µs, ms) for readability based on the P95 value.
 * - A `printFormattedTable()` method to print detailed results in a colored table format using [ConsoleOutputUtil].
 *
 * @property rawTimesNano The original list of execution times (in nanoseconds) for each
 * successfully measured iteration. Note that this list might be
 * smaller than the requested number of iterations if negative
 * durations were detected and skipped.
 * @property description An optional description provided for the benchmark run.
 */
@VibedIn(
  LLMModel.Gemini_2_5,
)
class BenchmarkResult(
  // Store the raw times, now passed as an immutable List
  val rawTimesNano: List<Long>,
  val description: String? = null, // Store the optional description
) {
  // Internal sorted immutable copy for efficient percentile/min/max calculation.
  // Lazily initialized to avoid sorting if only rawTimesNano is accessed.
  private val sortedTimesNano: List<Long> by lazy { rawTimesNano.sorted() }

  // Lazily calculate total time only when needed.
  private val totalTimeNano: Long by lazy { rawTimesNano.sum() }

  // Lazily calculate the display factor and units based on P95 time
  private val displayConfig: Pair<Long, String> by lazy { calculateDisplayConfig() }
  private val displayFactor: Long by lazy { displayConfig.first }
  private val displayUnits: String by lazy { displayConfig.second }

  /**
   * Returns a formatted string summarizing the benchmark results.
   *
   * Format: "Benchmark[description]: Iterations: N, Total: T UNIT, Min: MIN UNIT, P50: P50 UNIT, [P90, P95, P99 if N >= 10], Max: MAX UNIT"
   * or "BenchmarkResult(Iterations: N, ...)" if no description is provided.
   *
   * Automatically selects appropriate time units (ns, µs, ms) for display based on the P95 value.
   * Returns a specific message if no data points are available.
   */
  override fun toString(): String {
    val size = sortedTimesNano.size // Use sorted list size for consistency in percentile checks
    if (size == 0) {
      return "BenchmarkResult(Iterations: 0, No data points)"
    }

    // Reuse the formatting logic but without printing percentiles conditionally here
    return formatResultsString(displayFactor, displayUnits)
  }

  /** Calculates the appropriate display factor and unit based on P95 time. */
  private fun calculateDisplayConfig(): Pair<Long, String> {
    val size = sortedTimesNano.size
    if (size == 0) {
      return 1L to "nanos" // Default if no data
    }
    val p95Index = getPIndex(size, 95)
    val p95TimeNano = sortedTimesNano[p95Index]

    return when {
      // Use underscores for readability
      p95TimeNano < NANO_IN_MICRO -> 1L to "nanos"

      // Less than 1µs -> nanoseconds
      p95TimeNano < NANO_IN_MILLI -> NANO_IN_MICRO to "micros"

      // Less than 1ms -> microseconds
      else -> NANO_IN_MILLI to "millis" // Otherwise -> milliseconds
    }
  }

  /**
   * Prints the benchmark results in a formatted, colored table to the console
   * using [ConsoleOutputUtil.println].
   *
   * Example Table:
   * | Metric       |  (micros) |      (millis) |
   * |--------------|-----------|---------------|
   * | Min          |        85 |         0.085 |
   * | P50 (Median) |        96 |         0.096 |
   * | P90          |       111 |         0.111 |
   * | P95          |       121 |         0.121 |
   * | P99          |       262 |         0.262 |
   * | Max          |     5,633 |         5.633 |
   * | Total        |   107,846 |       107.846 |
   * | Iterations   |     1,000 |               |
   *
   * @param color The color to use for the output. Defaults to null (no color).
   */
  fun printFormattedTable(color: Color = Color.BLUE) {
    val size = sortedTimesNano.size
    if (size == 0) {
      // Use ConsoleOut directly
      ConsoleOutputUtil.println("BenchmarkResult: No data points available.", color)
      return
    }

    val output = StringBuilder()

    // --- Add Description ---
    description?.let {
      output.appendLine("#### Benchmark: $it")
    }

    // --- Define Table Structure ---
    val metricColWidth = 12
    val preciseUnitColWidth = 15
    val millisColWidth = 15
    val header =
      "| ${"Metric".padEnd(metricColWidth)} | ${
        ("($displayUnits)").padEnd(preciseUnitColWidth) // Use calculated precise unit
      } | ${"(millis)".padEnd(millisColWidth)} |"
    val separator = "|-${"-".repeat(metricColWidth)}-|-${"-".repeat(preciseUnitColWidth)}-|-${"-".repeat(millisColWidth)}-|"

    output.appendLine(header)
    output.appendLine(separator)

    // --- Helper to format a row ---
    fun addRow(
      metricName: String,
      valueNano: Long?,
    ) { // Allow null for stats that might not exist
      val preciseValueStr = valueNano?.let { formatScaledNumber(it, displayFactor) } ?: "N/A"
      val millisValueStr = valueNano?.let { formatMillis(it) } ?: "N/A"
      output.appendLine(
        "| ${metricName.padEnd(metricColWidth)} | ${preciseValueStr.padStart(preciseUnitColWidth)} | ${
          millisValueStr.padStart(millisColWidth)
        } |",
      )
    }

    // --- Add Metric Rows ---
    addRow("Min", sortedTimesNano.first())
    addRow("P50 (Median)", getPercentileValueNano(50.0))
    if (size >= 10) { // Only show detailed percentiles for larger samples
      addRow("P90", getPercentileValueNano(90.0))
      addRow("P95", getPercentileValueNano(95.0))
      addRow("P99", getPercentileValueNano(99.0))
    } else if (size > 1) {
      addRow("P95", getPercentileValueNano(95.0)) // Show P95 for smaller samples > 1
    }

    if (size >= 1000) {
      addRow("P99.9", getPercentileValueNano(99.9)) // Show P99.9 for large samples
    }

    addRow("Max", sortedTimesNano.last())

    addRow("Total", totalTimeNano)

    // --- Add Iterations Row (doesn't have time values) ---
    val iterationsStr = formatNum(size.toLong())
    output.appendLine(
      "| ${"Iterations".padEnd(metricColWidth)} | ${iterationsStr.padStart(preciseUnitColWidth)} | ${
        "".padEnd(millisColWidth) // Empty millis column for iterations
      } |",
    )

    // --- Print the final table using ConsoleOut companion object ---
    ConsoleOutputUtil.println(output.toString(), color)
  }

  /**
   * Calculates the duration value for a given percentile.
   * Returns null if the list is empty.
   *
   * @param p The percentile to calculate (supports fractional values like 99.9)
   */
  fun getPercentileValue(p: Double): Duration? = getPercentileValueNano(p)?.nanoseconds

  /**
   * Calculates the duration value for a given percentile.
   * Returns null if the list is empty.
   *
   * @param p The percentile to calculate (integer version for convenience)
   */
  fun getPercentileValue(p: Int): Duration? = getPercentileValue(p.toDouble())

  /**
   * Internal method to get percentile value in nanoseconds.
   * Used by internal formatting methods that need raw nano values.
   */
  private fun getPercentileValueNano(p: Double): Long? =
    if (sortedTimesNano.isEmpty()) {
      null
    } else {
      val index = getPIndex(sortedTimesNano.size, p)
      sortedTimesNano[index]
    }

  /**
   * Formats the basic benchmark statistics string (used by toString).
   * This is kept separate from the table printing.
   */
  private fun formatResultsString(
    factor: Long,
    units: String,
  ): String {
    val builder = StringBuilder()
    val size = sortedTimesNano.size // Use size of sorted list

    // --- Get Stats (from sorted list where appropriate) ---
    // Min/Max are efficient on sorted list
    val minNano = sortedTimesNano.first()
    val maxNano = sortedTimesNano.last()
    // Total time was calculated lazily from raw times

    // Add description if available
    description?.let { builder.append("Benchmark[$it]: ") }
      ?: builder.append("BenchmarkResult(")

    // --- Build Output String ---
    builder.append("Min: ${formatScaledNumber(minNano, factor)} $units, ")

    // Append percentiles calculated from the sorted list
    appendPercentileToString(builder, 50, factor, units) // P50 (Median)

    // Show advanced percentiles only with enough data points (e.g., >= 10)
    // This avoids misleading percentiles for very small sample sizes.
    if (size >= 10) {
      appendPercentileToString(builder, 90, factor, units)
      appendPercentileToString(builder, 95, factor, units)
      appendPercentileToString(builder, 99, factor, units)
    } else if (size > 1) {
      // For small N > 1, maybe just show P95 as it was used for scaling?
      appendPercentileToString(builder, 95, factor, units)
    }

    if (size > 1000) {
      appendPercentileToString(builder, 99.9, factor, units)
    }

    // Note: If size = 1, only P50 is shown (which equals Min and Max)

    builder.append("Max: ${formatScaledNumber(maxNano, factor)} $units, ") // No trailing comma/space

    builder.append("Iterations: ${formatNum(size.toLong())}, ")
    builder.append("Total: ${formatScaledNumber(totalTimeNano, factor)} $units")
    if (description == null) {
      builder.append(")") // Close parenthesis only if no description prefix
    }

    // Decided against printing raw values by default as it clutters output.
    // Callers can access `rawTimesNano` property if needed.

    return builder.toString()
  }

  /**
   * Helper to calculate, scale, format, and append a percentile string to the builder for toString().
   * Retrieves the value from the pre-sorted `sortedTimesNano` list.
   */
  private fun appendPercentileToString(
    builder: StringBuilder,
    p: Double,
    displayFactor: Long,
    displayUnits: String,
  ) {
    getPercentileValueNano(p)?.let { pValueNano ->
      val percentileLabel =
        if (p == p.toInt().toDouble()) {
          "P${p.toInt()}" // Show P50, P90, etc. for whole numbers
        } else {
          "P$p" // Show P99.9 for fractional values
        }
      builder.append(
        String.format("%s: %s %s, ", percentileLabel, formatScaledNumber(pValueNano, displayFactor), displayUnits),
      )
    }
  }

  /**
   * Helper to calculate, scale, format, and append a percentile string to the builder for toString().
   * Integer version for backward compatibility.
   */
  private fun appendPercentileToString(
    builder: StringBuilder,
    p: Int,
    displayFactor: Long,
    displayUnits: String,
  ) {
    appendPercentileToString(builder, p.toDouble(), displayFactor, displayUnits)
  }

  companion object {
    private const val NANO_IN_MICRO: Long = 1_000L
    private const val NANO_IN_MILLI: Long = 1_000_000L
    private const val MILLIS_IN_NANO_DOUBLE: Double = 1_000_000.0

    // Using ThreadLocal DecimalFormat for thread safety if used concurrently.
    // Keep the existing one for scaled numbers (usually integers with commas)
    private val numberFormatter: ThreadLocal<DecimalFormat> =
      ThreadLocal.withInitial {
        DecimalFormat("#,###") // Formats with thousand separators
      }

    /**
     * Separate formatter for milliseconds, ensuring 3 decimal places for precision.
     */
    private val millisFormatter: ThreadLocal<DecimalFormat> =
      ThreadLocal.withInitial { DecimalFormat("0.000") } // Format with 3 decimal places

    /**
     * Calculates the index in a sorted list corresponding to the p-th percentile.
     * Uses the ceiling method (Nearest Rank method rounding up), mapped to a 0-based index.
     * Ensures the returned index is within the valid bounds of the list [0, size-1].
     * Supports fractional percentiles like 99.9.
     *
     * @param size The total number of elements in the list (must be > 0).
     * @param p The percentile to calculate (must be between 0.0 and 100.0, inclusive).
     * @return The 0-based index for the percentile.
     * @throws IllegalArgumentException if size <= 0 or p is outside [0.0, 100.0].
     */
    internal fun getPIndex(
      size: Int,
      p: Double,
    ): Int {
      require(size > 0) { "Cannot calculate percentile index for an empty list (size=$size)." }
      require(p in 0.0..100.0) { "Percentile p must be between 0.0 and 100.0 (inclusive), but was $p." }

      // Calculate rank using floating point for accuracy: ceil((p / 100.0) * size)
      val rank = ceil((p / 100.0) * size)

      // Convert rank to 0-based index (rank - 1) and clamp to valid range [0, size - 1]
      // Clamping handles edge cases like p=100 mapping to index size-1.
      val index = (rank.toInt() - 1).coerceIn(0, size - 1)
      return index
    }

    /**
     * Calculates the index in a sorted list corresponding to the p-th percentile.
     * Integer version for backward compatibility.
     *
     * @param size The total number of elements in the list (must be > 0).
     * @param p The percentile to calculate (must be between 1 and 100, inclusive).
     * @return The 0-based index for the percentile.
     * @throws IllegalArgumentException if size <= 0 or p is outside [1, 100].
     */
    internal fun getPIndex(
      size: Int,
      p: Int,
    ): Int {
      require(p in 1..100) { "Percentile p must be between 1 and 100 (inclusive), but was $p." }
      return getPIndex(size, p.toDouble())
    }

    /**
     * Scales a nanosecond time value by a given factor and formats it with commas.
     * Uses rounding for conversion during scaling.
     *
     * @param nanoTime The time value in nanoseconds.
     * @param factor The scaling factor (e.g., 1 for ns, 1000 for µs, 1_000_000 for ms). Must be positive.
     * @return Formatted string representation of the scaled number. Returns "N/A" if factor <= 0.
     */
    private fun formatScaledNumber(
      nanoTime: Long,
      factor: Long,
    ): String {
      if (factor <= 0) return "N/A" // Guard against invalid factor

      val scaledValue =
        if (factor == 1L) {
          nanoTime // No scaling needed
        } else {
          // Use floating point division for accuracy when scaling, then round to Long
          (nanoTime.toDouble() / factor).roundToLong()
        }
      return formatNum(scaledValue)
    }

    /** Formats a Long number with thousand separators using a ThreadLocal DecimalFormat. */
    private fun formatNum(num: Long): String {
      // Get formatter for the current thread
      return numberFormatter.get().format(num)
    }

    /** Formats a nanosecond time value into milliseconds with 3 decimal places. */
    private fun formatMillis(nanoTime: Long): String {
      val millisValue = nanoTime.toDouble() / MILLIS_IN_NANO_DOUBLE
      // Get formatter for the current thread
      return millisFormatter.get().format(millisValue)
    }
  }
}
