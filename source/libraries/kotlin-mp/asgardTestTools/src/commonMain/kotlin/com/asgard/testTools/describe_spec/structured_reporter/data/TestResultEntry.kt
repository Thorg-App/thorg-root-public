package com.asgard.testTools.describe_spec.structured_reporter.data

import kotlin.time.Duration

/**
 * Represents a single test case result.
 *
 * @param testName The name of the test (leaf test name, e.g., "should do X")
 * @param fullPath Full hierarchical path from root to test, e.g., ["describe-1", "context-A", "should do X"]
 * @param status The test result status
 * @param duration Time taken to execute the test
 * @param errorMessage Error message if test failed (null for passed/skipped)
 */
data class TestResultEntry(
  val testName: String,
  val fullPath: List<String>,
  val status: TestResultStatus,
  val duration: Duration,
  val errorMessage: String? = null,
) {
  init {
    require(fullPath.isNotEmpty()) { "fullPath must not be empty" }
    require(fullPath.last() == testName) { "testName must match last element of fullPath" }
  }

  /** Returns the path without the leaf test name (container path). */
  val containerPath: List<String>
    get() = fullPath.dropLast(1)

  /** Returns the full path as a string using " > " separator. */
  fun fullPathAsString(): String = fullPath.joinToString(" > ")

  /** Duration in milliseconds for display purposes. */
  val durationMs: Long
    get() = duration.inWholeMilliseconds
}
