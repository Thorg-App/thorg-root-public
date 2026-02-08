package com.asgard.testTools.describe_spec.extensions

import com.asgard.core.out.LogLevel
import io.kotest.core.extensions.TestCaseExtension
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestResult

/**
 * Extension that carries metadata about allowed log levels for a specific test case.
 *
 * This extension allows individual tests to override the default log level verification
 * behavior by specifying which log levels are allowed and should not cause test failure.
 * The specifically allowed issue log levels will pass (non issue logs like INFO will also pass)
 *
 * @param allowedLogLevels Set of log levels that are allowed in this test and should
 *                        not trigger log level verification failures
 */
class LogCheckOverrideExtension(
  val allowedLogLevels: Set<LogLevel>,
) : TestCaseExtension {
  override suspend fun intercept(
    testCase: TestCase,
    execute: suspend (TestCase) -> TestResult,
  ): TestResult = execute(testCase)
}
