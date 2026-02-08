package com.asgard.core.util.time

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Provides descriptive statistics for a collection of Durations.
 *
 * Calculations include min, max, average, sum, count, and various percentiles
 * (p99, p95, p90, p85, p80, p75, p50, p25) using the Nearest Rank method.
 *
 * Instances should be created using the `DurationStats.fromCollection` factory method
 * or the `Collection<Duration>.toDurationStats()` extension function.
 *
 * @property min The minimum duration in the collection.
 * @property max The maximum duration in the collection.
 * @property average The average duration of all elements in the collection.
 * @property p99 The 99th percentile duration.
 * @property p95 The 95th percentile duration.
 * @property p90 The 90th percentile duration.
 * @property p85 The 85th percentile duration.
 * @property p80 The 80th percentile duration.
 * @property p75 The 75th percentile duration (third quartile).
 * @property p50 The 50th percentile duration (median).
 * @property p25 The 25th percentile duration (first quartile).
 * @property count The total number of durations in the collection.
 * @property sum The sum of all durations in the collection.
 *
 * Prompted edge cases:
 * - Empty collection -> throw
 * - Percentiles -> Nearest Rank
 * - Null values -> throw
 *
 * @throws IllegalArgumentException if the input collection is empty or contains null values.
 */
@VibedIn(
  LLMModel.Gemini_2_5,
  additionalInfo = "Reviewed by o3-high: 'The implementation appears mathematically sound.'",
)
@Serializable
data class DurationStats internal constructor(
  val min: Duration,
  val max: Duration,
  val average: Duration,
  val p99: Duration,
  val p95: Duration,
  val p90: Duration,
  val p85: Duration,
  val p80: Duration,
  val p75: Duration,
  val p50: Duration,
  val p25: Duration,
  val count: Int,
  val sum: Duration,
) : AsgardSerializable {
  companion object {
    /**
     * Creates a [DurationStats] instance from a collection of [Duration] objects.
     *
     * @param collection The collection of durations to analyze. Must not be empty and must not contain nulls.
     * @return A [DurationStats] object summarizing the collection.
     * @throws IllegalArgumentException if the collection is empty or contains null values.
     */
    fun fromCollection(collection: Collection<Duration>): DurationStats {
      require(collection.isNotEmpty()) { "Input collection cannot be empty." }
      // Check for nulls explicitly, although Kotlin's type system helps
      require(collection.all { it != null }) { "Input collection cannot contain null values." }

      val sortedList = collection.sorted()
      val count = sortedList.size
      val nanosecondValues = sortedList.map { it.inWholeNanoseconds } // Use Long for precision

      // --- Basic Stats ---
      val minDuration = sortedList.first()
      val maxDuration = sortedList.last()
      val sumNanos = nanosecondValues.sum()
      val sumDuration = sumNanos.nanoseconds
      val avgNanos = sumNanos.toDouble() / count
      val averageDuration = avgNanos.roundToLong().nanoseconds

      // --- Percentiles (Nearest Rank Method) ---
      // Formula: Index = ceil(P / 100 * N) - 1 (0-based index)
      fun getPercentile(percentile: Int): Duration {
        val rank = ceil(percentile / 100.0 * count)
        // Subtract 1 for 0-based index, ensure it's within bounds
        val index = (rank.toInt() - 1).coerceIn(0, count - 1)
        return sortedList[index]
      }

      val p99Duration = getPercentile(99)
      val p95Duration = getPercentile(95)
      val p90Duration = getPercentile(90)
      val p85Duration = getPercentile(85)
      val p80Duration = getPercentile(80)
      val p75Duration = getPercentile(75)
      val p50Duration = getPercentile(50)
      val p25Duration = getPercentile(25)

      return DurationStats(
        min = minDuration,
        max = maxDuration,
        average = averageDuration,
        p99 = p99Duration,
        p95 = p95Duration,
        p90 = p90Duration,
        p85 = p85Duration,
        p80 = p80Duration,
        p75 = p75Duration,
        p50 = p50Duration,
        p25 = p25Duration,
        count = count,
        sum = sumDuration,
      )
    }
  }

  override fun toJson(): String = AsgardJson.toJson(kotlinx.serialization.serializer(), this)
}

/**
 * Calculates descriptive statistics for this collection of [Duration] objects.
 *
 * This is a convenience function that calls [DurationStats.fromCollection].
 *
 * @receiver The collection of durations to analyze. Must not be empty and must not contain nulls.
 * @return A [DurationStats] object summarizing the collection.
 * @throws IllegalArgumentException if the collection is empty or contains null values.
 * @see DurationStats
 */
fun Collection<Duration>.toDurationStats(): DurationStats = DurationStats.fromCollection(this)
