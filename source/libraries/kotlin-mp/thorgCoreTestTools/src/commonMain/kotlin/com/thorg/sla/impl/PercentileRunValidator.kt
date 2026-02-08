package com.thorg.sla.impl

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.serialization.JsonUtil
import com.thorg.sla.data.ValidationPercentiles
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.time.Duration

/**
 * Records run durations and validates them against expected percentile SLAs (P90, P50).
 *
 * @param expectedPercentiles The target P90 and P50 durations.
 */
@LLMAssisted(
  [LLMModel.Gemini_2_5, LLMModel.Gpt_O3_mini_high],
  additionalInfo =
    "Looked at percentile math without writing it out on paper. " +
      "Code was created with gemini and then validated with O3-mini-high",
)
class PercentileRunValidator(
  private val howManyNotes: Int,
  private val expectedPercentiles: ValidationPercentiles,
  outFactory: OutFactory,
) {
  val out = outFactory.getOutForClass(PercentileRunValidator::class)

  // Use val for the list reference itself, making the reference immutable,
  // even though the list content is mutable internally.
  private val recordedDurations: MutableList<Duration> = mutableListOf()

  /**
   * Records the duration of a single run.
   *
   * @param elapsed The duration to record.
   */
  fun record(elapsed: Duration) {
    recordedDurations.add(elapsed)
  }

  /**
   * Calculates the actual P90 and P50 percentiles from the recorded durations
   * and validates them against the expected values provided during construction.
   *
   * @throws IllegalStateException if not enough runs have been recorded to calculate
   * the required percentiles (minimum 10 for P90) or if any SLA is violated.
   */
  suspend fun validateSLAIsMet() {
    // --- Minimum Run Count Validation ---
    // P90 requires at least 10 runs to be meaningful.
    // P50 technically only needs 2, but P90 dictates the overall minimum here.
    val minimumRunsNeeded = 10
    if (recordedDurations.size < minimumRunsNeeded) {
      throw IllegalStateException(
        "Not enough runs recorded (${recordedDurations.size}) to validate P90 SLA. " +
          "Minimum $minimumRunsNeeded runs required.",
      )
    }

    // --- Percentile Calculation ---
    // Sort durations ascending to calculate percentiles easily.
    val sortedDurations = recordedDurations.sorted()

    // Calculate index using the ceiling method (nearest rank) for 0-based index.
    // Example: For 10 items, P90 index is ceil(0.9 * 10) - 1 = 9 - 1 = 8 (the 9th item).
    // Example: For 11 items, P90 index is ceil(0.9 * 11) - 1 = ceil(9.9) - 1 = 10 - 1 = 9 (the 10th item).
    val p90Index = (ceil(0.9 * sortedDurations.size) - 1).toInt()
    val p50Index = (ceil(0.5 * sortedDurations.size) - 1).toInt()

    // Ensure indices are within bounds (should be fine with the minimum run check, but belt-and-suspenders).
    val actualP90 = sortedDurations[p90Index.coerceIn(0, sortedDurations.lastIndex)]
    val actualP50 = sortedDurations[p50Index.coerceIn(0, sortedDurations.lastIndex)]

    // --- SLA Validation ---
    val violations = mutableListOf<String>()

    if (actualP90 > expectedPercentiles.p90) {
      violations.add(
        "P90 SLA VIOLATED: Actual=[$actualP90], Expected <= [${expectedPercentiles.p90}]",
      )
    }
    if (actualP50 > expectedPercentiles.p50) {
      violations.add(
        "P50 SLA VIOLATED: Actual=[$actualP50], Expected <= [${expectedPercentiles.p50}]",
      )
    }

    // --- Report Violations ---
    if (violations.isNotEmpty()) {
      throw IllegalStateException(
        "SLA violation(s) detected after ${recordedDurations.size} runs:\n" +
          violations.joinToString("\n") +
          "\n--- Recorded Durations (Sorted) ---\n" +
          sortedDurations.joinToString("\n") { it.toString() },
      )
    }

    // If no exception is thrown, the SLA is considered met.
    // Optionally, add logging here for success if desired.
    out.infoHighlight(
      "percentile-sla-validation-passed",
      Val(
        PercentileRunSuccessResult(
          howManyNotes = howManyNotes,
          expected = expectedPercentiles,
          actual = ValidationPercentiles(actualP90, actualP50),
        ),
        ValType.PERCENTILE_RUN_SUCCESS_RESULT,
      ),
    )
  }
}

@Serializable
data class PercentileRunSuccessResult(
  val howManyNotes: Int,
  val expected: ValidationPercentiles,
  val actual: ValidationPercentiles,
) : AsgardSerializable {
  override fun toJson(): String = JsonUtil.toJson(serializer(), this)
}
