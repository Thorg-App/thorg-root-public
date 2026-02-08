package com.asgard.testTools.describe_spec.extensions

import com.asgard.testTools.describe_spec.structured_reporter.TestResultCollector
import io.kotest.core.extensions.TestCaseExtension
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestResult
import io.kotest.core.test.TestType

/**
 * TestCaseExtension that collects test results for structured reporting.
 *
 * Records results only for leaf tests (TestType.Test), not for container
 * blocks like describe/context.
 *
 * @param collector The collector that accumulates test results
 */
class StructuredTestReporterExtension(
  private val collector: TestResultCollector,
) : TestCaseExtension {

  override suspend fun intercept(
    testCase: TestCase,
    execute: suspend (TestCase) -> TestResult,
  ): TestResult {
    val result = execute(testCase)

    // Only record leaf tests (not describe/context containers)
    if (testCase.type == TestType.Test) {
      collector.record(testCase, result)
    }

    return result
  }
}
