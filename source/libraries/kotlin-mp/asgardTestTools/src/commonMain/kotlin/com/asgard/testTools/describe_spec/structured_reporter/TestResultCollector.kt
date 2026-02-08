package com.asgard.testTools.describe_spec.structured_reporter

import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultEntry
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultStatus
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration

/**
 * Thread-safe collector for test results.
 *
 * Accumulates test results during spec execution and provides them
 * for report generation after the spec completes.
 */
class TestResultCollector {
  private val results = mutableListOf<TestResultEntry>()
  private val mutex = Mutex()

  /**
   * Records a test result.
   *
   * @param testCase The Kotest test case
   * @param result The test result from Kotest
   */
  suspend fun record(testCase: TestCase, result: TestResult) {
    val entry = testCase.toTestResultEntry(result)
    mutex.withLock {
      results.add(entry)
    }
  }

  /** Returns a copy of all collected results. */
  suspend fun getResults(): List<TestResultEntry> = mutex.withLock {
    results.toList()
  }

  /** Clears all collected results. */
  suspend fun clear() = mutex.withLock {
    results.clear()
  }
}

/**
 * Converts a Kotest TestCase and TestResult to our TestResultEntry.
 */
private fun TestCase.toTestResultEntry(result: TestResult): TestResultEntry {
  val fullPath = buildTestPath()
  val testName = fullPath.last()
  val status = result.toTestResultStatus()
  val duration = result.duration
  val errorMessage = result.errorOrNull?.message

  return TestResultEntry(
    testName = testName,
    fullPath = fullPath,
    status = status,
    duration = duration,
    errorMessage = errorMessage,
  )
}

/**
 * Builds the full path from root to this test case by walking up the parent chain.
 */
private fun TestCase.buildTestPath(): List<String> {
  val path = mutableListOf<String>()
  var current: TestCase? = this

  while (current != null) {
    path.add(0, current.name.testName)
    current = current.parent
  }

  return path
}

/**
 * Converts Kotest TestResult to our TestResultStatus.
 * Merges Error into Failed per review feedback.
 */
private fun TestResult.toTestResultStatus(): TestResultStatus = when (this) {
  is TestResult.Success -> TestResultStatus.PASSED
  is TestResult.Failure, is TestResult.Error -> TestResultStatus.FAILED
  is TestResult.Ignored -> TestResultStatus.SKIPPED
}
