package com.asgard.testTools.describe_spec.extensions

import com.asgard.core.out.OutFactory
import io.kotest.core.extensions.TestCaseExtension
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestResult

/**
 * Ko-test extension that will ignore subsequent tests after the first failure.
 *
 * Main use case are load tests, if we fail at X we don't need to try 10X or 100X.
 *  */
class StopOnFirstFailureExtension(
  outFactory: OutFactory,
) : TestCaseExtension {
  private val out = outFactory.getOutForClass(StopOnFirstFailureExtension::class)
  private var hasFailed = false

  override suspend fun intercept(
    testCase: TestCase,
    execute: suspend (TestCase) -> TestResult,
  ): TestResult {
    if (hasFailed) {
      val msg = "test=[${testCase.name.testName}] was skipped due to previous failure"

      out.info(msg)

      return TestResult.Ignored(msg)
    }

    val result = execute(testCase)

    when (result) {
      is TestResult.Error, is TestResult.Failure -> {
        hasFailed = true
      }

      is TestResult.Success, is TestResult.Ignored -> {
        // Do nothing, the test passed or was ignored
      }
    }

    return result
  }
}
