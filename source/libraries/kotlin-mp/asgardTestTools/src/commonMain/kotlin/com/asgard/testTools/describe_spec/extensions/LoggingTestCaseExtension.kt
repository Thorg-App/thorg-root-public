package com.asgard.testTools.describe_spec.extensions

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.testTools.describe_spec.LogLinesVerificationError
import com.asgard.testTools.describe_spec.WrappedTestError
import com.asgard.testTools.describe_spec.WrappedTestFailure
import io.kotest.core.extensions.TestCaseExtension
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestResult

/** Use case at creation to see which thread the tests are running on. */
class LoggingTestCaseExtension(
  private val testOutManager: TestOutManager,
  private val shouldDumpOutLinesOnTestError: Boolean,
  private val autoVerifyNoOutLinesAtOrAbove: LogLevel?,
  private val autoClearOutLinesAfterTest: Boolean,
) : TestCaseExtension {
  val out = testOutManager.outFactory.getOutForClass(LoggingTestCaseExtension::class)

  override suspend fun intercept(
    testCase: TestCase,
    execute: suspend (TestCase) -> TestResult,
  ): TestResult {
    // Add new line in STDOUT to make it easier to read the output. This purposely won't
    // affect the out-data lines.
    println()
    println("--------------------------------------------------------------------------------")

    out.info("BEFORE_TEST: ${testCase.name.testName}")

    val result = execute(testCase)

    out.info("AFTER_TEST: ${testCase.name.testName}")

    val resultOverride: TestResult = getResultOverrideWithOutDump(result, testCase)

    // Ok we performed all the checks and dumping of out-lines by now, so now we will
    // clear the out-lines if we are directed to do so
    if (autoClearOutLinesAfterTest) {
      testOutManager.clearAccumulatedLines()
    }

    return resultOverride
  }

  private suspend fun getResultOverrideWithOutDump(
    result: TestResult,
    testCase: TestCase,
  ): TestResult {
    // Error is when non-assertion exception is thrown, while failure when its assertion failure.
    if (shouldDumpOutLinesOnTestError && result.isErrorOrFailure) {
      if (result.errorOrNull != null) {
        out.log(
          LogLevel.ERROR,
          "Error occurred in test=[${testCase.name}], error=[${result.errorOrNull?.message}]",
          Val(result.errorOrNull, ValType.THROWABLE_KT),
        )
      }

      // When we error/fail the test we deem it helpful to have easy access to the
      // related out messages.
      return wrapTestResultWithOutMessageDumpFileLocation(result)
    }

    // We only want to do potential check for log lines level if the test has passed
    // otherwise we want the original failure message to take precedence.
    if (result.isSuccess) {
      val logCheckResult = checkIfWeHaveFailureDueToLogLines(testCase, result)

      if (logCheckResult != null) {
        return logCheckResult
      }
    }

    // No need to override the result or dump output lines
    return result
  }

  private suspend fun checkIfWeHaveFailureDueToLogLines(
    testCase: TestCase,
    result: TestResult,
  ): TestResult? {
    // Check if test has log check override extension
    val logCheckOverride =
      testCase.config.extensions
        .filterIsInstance<LogCheckOverrideExtension>()
        .firstOrNull()

    if (logCheckOverride != null) {
      // Check if there are any log lines that are NOT in the allowed set
      // But always allow harmless levels (TRACE, DEBUG, INFO_CHATTER, INFO_VERBOSE, INFO, INFO_HIGHLIGHT)
      val logLines = testOutManager.accumulatedLines()

      val alwaysAllowedLevels = LogLevel.entries.filter { !it.isIssue }
      val effectiveAllowedLevels = logCheckOverride.allowedLogLevels + alwaysAllowedLevels

      val disallowedLines =
        logLines.filter { line ->
          line.logLevel !in effectiveAllowedLevels
        }

      if (disallowedLines.isNotEmpty()) {
        val disallowedLogLevels = disallowedLines.map { it.logLevel }.distinct()
        return TestResult.Error(
          result.duration,
          LogLinesVerificationError(
            "Test configured to allow log levels ${logCheckOverride.allowedLogLevels} " +
              "(plus always-allowed info levels) but found disallowed log levels: $disallowedLogLevels. " +
              "Dumping out lines to file=[${testOutManager.dumpAccumulatedLinesToTmpFile()}]",
          ),
        )
      }
    } else {
      // Use default log level verification, if there were not a more specific override.
      if (autoVerifyNoOutLinesAtOrAbove != null &&
        testOutManager.anyLinesAtOrAbove(autoVerifyNoOutLinesAtOrAbove)
      ) {
        return errorResultAsLogLinesVerifyFailed(result, autoVerifyNoOutLinesAtOrAbove)
      }
    }

    return null
  }

  private suspend fun errorResultAsLogLinesVerifyFailed(
    result: TestResult,
    logLevel: LogLevel,
  ): TestResult {
    val failureMessage = testOutManager.createMessageForOffendingLinesBreachDumpsLogs(logLevel)

    return TestResult.Error(
      result.duration,
      LogLinesVerificationError(
        failureMessage,
      ),
    )
  }

  /** This method will pull down the out messages that are currently accumulated.
   *  Put them into a tmp file and add the file location into test failure message. */
  private suspend fun wrapTestResultWithOutMessageDumpFileLocation(result: TestResult): TestResult {
    if (result.isError) {
      val error = result as TestResult.Error

      return TestResult.Error(
        result.duration,
        WrappedTestError(
          dumpLogsAndFormatMessage(result),
          error.cause,
        ),
      )
    }

    if (result.isFailure) {
      val failure = result as TestResult.Failure

      return TestResult.Failure(
        result.duration,
        WrappedTestFailure(
          dumpLogsAndFormatMessage(result),
          failure.cause,
        ),
      )
    }

    throw IllegalStateException("[Unexpected_TestResult_Type]:${result::class.simpleName}")
  }

  private suspend fun dumpLogsAndFormatMessage(result: TestResult): String {
    val dumpedOutLinesFile = testOutManager.dumpAccumulatedLinesToTmpFile()

    // We have a failure so these dumped logs will have the visibility of a test failure.
    //
    // There is a good chance that these logs will have DATA_ERROR+ level of logs,
    // so let's clear them out so that subsequent tests don't fail due to those DATA_ERROR+
    // logs still being present (to avoid false positive failures).
    testOutManager.clearAccumulatedLines()

    val failureMsg = result.errorOrNull?.message

    return "ORIGINAL_EXC_MSG=[$failureMsg]. WRAP_MSG=[Wrapping [${result::class.simpleName}] to dump log lines, see exception-cause for details. Dumped out lines that were in test out accumulator to file=[$dumpedOutLinesFile]]"
  }
}
