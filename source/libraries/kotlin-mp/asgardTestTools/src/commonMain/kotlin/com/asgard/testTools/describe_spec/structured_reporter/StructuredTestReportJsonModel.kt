@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.describe_spec.structured_reporter

import com.asgard.testTools.describe_spec.structured_reporter.data.SpecTestResults
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultEntry
import kotlinx.serialization.Serializable

/**
 * Serializable DTO mirroring [SpecTestResults] for JSON output.
 *
 * Uses primitive types (String, Long, Int) to avoid custom serializers
 * for Kotlin time types (Instant, Duration).
 */
@Serializable
internal data class SpecTestResultsJson(
  val specClassName: String,
  val timestamp: String,
  val totalDurationMs: Long,
  val overallStatus: String,
  val passed: Int,
  val failed: Int,
  val skipped: Int,
  val tests: List<TestResultEntryJson>,
)

/**
 * Serializable DTO mirroring [TestResultEntry] for JSON output.
 */
@Serializable
internal data class TestResultEntryJson(
  val testName: String,
  val fullPath: List<String>,
  val status: String,
  val durationMs: Long,
  val errorMessage: String? = null,
)

/**
 * Maps the domain model to the JSON-serializable DTO.
 */
internal fun SpecTestResults.toJsonModel(): SpecTestResultsJson = SpecTestResultsJson(
  specClassName = specClassName,
  timestamp = timestamp.toString(),
  totalDurationMs = totalDuration.inWholeMilliseconds,
  overallStatus = overallStatus.name,
  passed = passedCount,
  failed = failedCount,
  skipped = skippedCount,
  tests = results.map { it.toJsonModel() },
)

private fun TestResultEntry.toJsonModel(): TestResultEntryJson = TestResultEntryJson(
  testName = testName,
  fullPath = fullPath,
  status = status.name,
  durationMs = durationMs,
  errorMessage = errorMessage,
)
