@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.describe_spec.structured_reporter.data

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Aggregates all test results for a single spec class.
 *
 * @param specClassName Fully qualified class name of the spec (e.g., "com.example.MySpecTest")
 * @param results List of individual test results
 * @param timestamp When the tests were run
 */
data class SpecTestResults(
  val specClassName: String,
  val results: List<TestResultEntry>,
  val timestamp: Instant,
) {
  /** Overall status: FAILED if any test failed, SKIPPED if all skipped, PASSED otherwise. */
  val overallStatus: TestResultStatus
    get() = when {
      results.any { it.status == TestResultStatus.FAILED } -> TestResultStatus.FAILED
      results.isNotEmpty() && results.all { it.status == TestResultStatus.SKIPPED } -> TestResultStatus.SKIPPED
      else -> TestResultStatus.PASSED
    }

  /** List of failed test entries. */
  val failedTests: List<TestResultEntry>
    get() = results.filter { it.status == TestResultStatus.FAILED }

  /** Total duration of all tests. */
  val totalDuration: Duration
    get() = results.map { it.duration }.fold(Duration.ZERO) { acc, d -> acc + d }

  /** Number of passed tests. */
  val passedCount: Int
    get() = results.count { it.status == TestResultStatus.PASSED }

  /** Number of failed tests. */
  val failedCount: Int
    get() = results.count { it.status == TestResultStatus.FAILED }

  /** Number of skipped tests. */
  val skippedCount: Int
    get() = results.count { it.status == TestResultStatus.SKIPPED }
}
