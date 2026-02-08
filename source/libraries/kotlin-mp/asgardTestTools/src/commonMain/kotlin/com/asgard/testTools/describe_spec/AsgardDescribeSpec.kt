@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.describe_spec

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.file.FileExtension
import com.asgard.core.file.toVal
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.testTools.tmpFileInOutDirectory
import com.asgard.testTools.describe_spec.data.ExpectedOrder
import com.asgard.testTools.describe_spec.extensions.AsgardPostAfterSpecAction
import com.asgard.testTools.describe_spec.extensions.LogCheckOverrideExtension
import com.asgard.testTools.describe_spec.extensions.LoggingTestCaseExtension
import com.asgard.testTools.describe_spec.extensions.PostAfterSpecExtension
import com.asgard.testTools.describe_spec.extensions.StopOnFirstFailureExtension
import com.asgard.testTools.describe_spec.extensions.StructuredTestReporterExtension
import com.asgard.testTools.describe_spec.structured_reporter.StructuredTestReportWriter
import com.asgard.testTools.describe_spec.structured_reporter.TestResultCollector
import com.asgard.testTools.describe_spec.structured_reporter.data.SpecTestResults
import com.asgard.testTools.describe_spec.util.TestRetrier
import com.asgard.testTools.extensionMethods.verifyFunctionMarkerOrder
import io.kotest.core.spec.Spec
import io.kotest.core.spec.style.DescribeSpec
import kotlin.time.Clock
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope

class LogLinesVerificationError(
  message: String,
) : Throwable(message)

class WrappedTestError(
  message: String,
  cause: Throwable,
) : Throwable("$message\nCaused by: ${cause.message}\n${cause.stackTraceToString()}", cause)

class WrappedTestFailure(
  message: String,
  cause: Throwable,
) : AssertionError("$message\nCaused by: ${cause.message}\n${cause.stackTraceToString()}", cause)

/**
 * Extension of DescribeSpec so that we can modify the behavior of DescribeSpec
 * in one place.
 *
 * ### Usage notes
 * - When tests fail they [[AsgardDescribeSpec]] will dump the out-lines from
 *   [[AsgardDescribeSpec.outFactory]] to a new temporary JSONL file. It will show the file
 *   path in the test error message. Additionally, LAST test that failed will have it's
 *   out lines dumped to [[TestOutManagerStatic.CACHED_LAST_DUMPED_OUT_FILE]].
 *
 * ### Example Usage:
 * Take a look at 'AsgardDescribeSpecInActionIntegTest' to try this out in isolated example.
 *
 * ### Implementation Notes:
 * Example of extending describe spec in sandbox:
 *  [extend kotest DescribeSpec](http://www.glassthought.com/notes/jgs7jw29dfhyfzeo6q9kvea)
 *
 * Note 'ThorgDescribeSpec.()' signature syntax is needed to be able to call the 'describe/it'
 * without using 'this.describe'
 *
 * #### Post afterSpec
 * We have a custom extension [[PostAfterSpecExtension]] that runs after the afterSpec,
 * And the actions for it are in [[AsgardPostAfterSpecAction]].
 */
abstract class AsgardDescribeSpec(
  body: AsgardDescribeSpec.() -> Unit = {},
  private val config: AsgardDescribeSpecConfig = AsgardDescribeSpecConfig(),
) : DescribeSpec() {
  val testOutManager = config.testOutManager

  /** This [[OutFactory]] can be used by tests that inherit from [[AsgardDescribeSpec]] */
  val outFactory = testOutManager.outFactory
  private val out = outFactory.getOutForClass(AsgardDescribeSpec::class)

  val fileSeparator = SimplifiedOS.get().fileSeparator

  /** Collector for structured test reporting (only instantiated when enabled). */
  private val structuredTestResultCollector: TestResultCollector? =
    if (config.enableStructuredTestReporter) TestResultCollector() else null

  init {
    addExtensions()

    body() // Execute the user-defined spec body
  }

  private fun addExtensions() {
    extension(
      LoggingTestCaseExtension(
        testOutManager,
        shouldDumpOutLinesOnTestError = config.shouldDumpOutLinesOnTestError,
        autoVerifyNoOutLinesAtOrAbove = config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove,
        autoClearOutLinesAfterTest = config.autoClearOutLinesAfterTest,
      ),
    )
    if (config.shouldStopOnFirstFailure) {
      extensions(
        StopOnFirstFailureExtension(outFactory),
      )
    }

    // Add structured test reporter if enabled
    if (structuredTestResultCollector != null) {
      extension(StructuredTestReporterExtension(structuredTestResultCollector))
    }

    extension(
      PostAfterSpecExtension(
        outFactory,
      ) { spec ->
        // Add the AfterSpecCompletedExtension for final cleanup that runs after
        // all afterSpec methods
        AsgardPostAfterSpecAction(
          testOutManager,
          outFactory,
          this::verifyLogErrorsIfConfiguredForIt,
        ).execute(spec)

        // Write structured test report after spec completes (if enabled)
        writeStructuredTestReportIfEnabled(spec)
      },
    )
  }

  /** Writes structured test report to file if enabled. */
  private suspend fun writeStructuredTestReportIfEnabled(spec: Spec) {
    val collector = structuredTestResultCollector ?: return

    val results = collector.getResults()
    val specClassName = spec::class.qualifiedName ?: spec::class.simpleName ?: "UnknownSpec"

    val specTestResults = SpecTestResults(
      specClassName = specClassName,
      results = results,
      timestamp = Clock.System.now(),
    )

    val outputFile = StructuredTestReportWriter.write(specTestResults, outFactory)
    if (outputFile != null) {
      out.info("structured_test_report_written", outputFile.toVal())
    }
  }

  override suspend fun beforeSpec(spec: Spec) {
    super.beforeSpec(spec)

    testOutManager.clearAccumulatedLines()

    if (config.overrideLogLevelProvider != null) {
      testOutManager.overrideLogLevelProvider(config.overrideLogLevelProvider)
    }

    out.info("BEFORE_SPEC: ${spec::class.simpleName}")
  }

  private suspend fun verifyLogErrorsIfConfiguredForIt(spec: Spec) {
    if (config.afterTestLogLevelVerifyConfig is AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove) {
      val logLevel =
        config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove!!

      if (testOutManager.anyLinesAtOrAbove(logLevel)) {
        throw AssertionError(
          testOutManager.createMessageForOffendingLinesBreachDumpsLogs(logLevel),
        )
      }
    }
  }

  /**
   * Clears the accumulated lines. This is special case usage, and in general we should
   * aim to use the constructor parameter 'autoClearOutLinesAfterTest' to let framework
   * deal with clearing output lines. */
  suspend fun clearOutLines() {
    testOutManager.clearAccumulatedLines()
  }


  /**
   * Verifies log levels according to [AsgardDescribeSpecConfig.afterTestLogLevelVerifyConfig],
   * then clears the accumulated out lines.
   *
   * Use case: Endurance tests that want to periodically verify and clear logs
   * to prevent memory accumulation while respecting the configured log level checks.
   *
   * Note: Uses try/finally to ensure logs are ALWAYS cleared, even if verification fails.
   * This is critical for memory leak prevention - the primary goal of this method.
   */
  suspend fun verifyAndClearLogs() {
    try {
      if (config.afterTestLogLevelVerifyConfig is AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove) {
        val logLevel = config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove!!
        verifyNoOutLinesAtOrAbove(logLevel)
      }
    } finally {
      clearOutLines()
    }
  }

  suspend fun verifyNoOutLinesAtOrAbove(logLevel: LogLevel) {
    testOutManager.verifyNoLinesAtOrAbove(logLevel)
  }

  suspend fun anyOutLinesAtOrAbove(logLevel: LogLevel): Boolean = testOutManager.anyLinesAtOrAbove(logLevel)

  /**
   * Get the out-lines that are currently accumulated.
   *
   * #### Main Use case:
   * - Allow checking that particular out lines were logged.
   *
   * #### Usage Notes:
   * We will auto clear out lines at the beginning of the spec. But if you plan to use this
   * method for verifying out lines, to avoid grabbing out lines from some other test:
   * - make sure [[AsgardDescribeSpecConfig.autoClearOutLinesAfterTest]] is set to true
   * - you can also call [[AsgardDescribeSpec.clearOutLines]] yourself within the test if
   *   test requires clearing of lines within it.
   *   */
  suspend fun getOutLines(): List<OutDataLine> {
    require(config.autoClearOutLinesAfterTest) {
      "You are trying to get out lines, but " +
        "[${AsgardDescribeSpecConfig::autoClearOutLinesAfterTest.name}] is not set to [true]. " +
        "This could lead to out lines from other tests being included in the output " +
        "and making it confusing to do test troubleshooting. Hence, make sure you set ${AsgardDescribeSpecConfig::autoClearOutLinesAfterTest.name} to [true] " +
        "in your instance of [${this::class.simpleName}]. " +
        "Note you can also call [${this::clearOutLines.name}] " +
        "within your test, but [${AsgardDescribeSpecConfig::autoClearOutLinesAfterTest.name}] " +
        "is required to be set to [true]."
    }

    return testOutManager.accumulatedLines()
  }

  /** @fileToDumpTo By default, we want to place this file within the workspace so that
   *  we can access it from Jenkins UI. */
  suspend fun dumpOutLinesToFile(fileToDumpTo: File = tmpFileInOutDirectory(FileExtension.JSONL)): File =
    testOutManager.dumpAccumulatedLinesToFile(
      fileToDumpTo,
    )

  /**
   * Registers test which verifies the function marker order in the out-lines.
   *
   * Function markers are log lines that have been logged with values of
   * [[ValType.FUNCTION_MARKER]].
   *
   * **Usage Notes:**
   * - This extension function is only available in AsgardDescribeSpec (or its subclasses).
   * - It assumes that the [[outFactory]] from [[AsgardDescribeSpec]] has been used in test
   *   to be able to use [[getOutLines]] method
   *
   * @param expectedOrder A vararg of function marker names in the expected order.
   */
  suspend fun DescribeSpecContainerScope.itVerifyFuncOrder(expectedOrder: ExpectedOrder) {
    // Construct a descriptive test case name.
    val description = "THEN the following are called in order=$expectedOrder"
    // Register the test using the DSL context.
    it(description) {
      // Here, 'this@AsgardDescribeSpec' is available because the function is a member of AsgardDescribeSpec.
      getOutLines().verifyFunctionMarkerOrder(expectedOrder)
    }
  }

  /**
   * Registers a test case with a retry mechanism.
   *
   * When the test block fails with retryable exception, it is retried up to specified attempts.
   *
   * Main use case for such retry are load tests with SLAs. If we were to make SLA to always pass
   * with load test then it would require SLA to not be very tight, hence seeing retry as a decent
   * simple way to keeping SLA reasonably tight while keeping load tests stably passing.
   *
   * @param preTestBlock this is going to get called prior to running the test block. If there is
   * exception in test block and test block needs to get re-run this preTestBlock will get called again.
   * This is useful if there need to be some state setup prior to running the test block. If there is
   * exception in this call it will not be retried.
   * @param testBlock The suspend test block to execute. This will be retried up to max
   * attempts specified.
   * @param testName Descriptive name of the test case.
   * @param retryableTestConfig configuration containing max attempts and retryable exceptions.
   * @param onRetryableFailure invoked on retryable failure.
   */
  suspend fun DescribeSpecContainerScope.itWithRetry(
    testName: String,
    preTestBlock: suspend () -> Unit = {},
    testBlock: suspend () -> Unit,
    retryableTestConfig: RetryableTestConfig,
    onRetryableFailure: suspend (Throwable, Int) -> Unit = { exc, attempt ->
      // We are setting this as INFO as we don't want the tests to be deemed as failed
      // due to log checking for errors.
      this@AsgardDescribeSpec
        .out
        .info(
          "Retryable attempt [$attempt] failed with exception: ${exc.message}",
          Val(exc, ValType.THROWABLE_KT),
        )
    },
  ) {
    it(testName) {
      TestRetrier.retryForTest(
        retryableTestConfig.maxTestAttemptCount,
        retryableTestConfig.retryableExceptions,
        preTestBlock,
        onRetryableFailure,
        testBlock,
      )
    }
  }

  /**
   * Creates a LogCheckOverrideExtension to expect certain log levels in a test.
   *
   * This extension should be used in test configuration to override the default
   * log level verification behavior for individual tests.
   *
   * @param allowedLogLevels The log levels that are allowed in this test and should
   *                        not cause test failure
   *
   * Note: non issue log levels (INFO, DEBUG) are always allowed.
   *
   * ### Example Usage:
   * ```kotlin
   * it("test that logs expected errors").config(
   *   extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR, LogLevel.DATA_ERROR))
   * ) {
   *   out.error("this error is expected")
   *   out.dataError("this data error is also expected")
   *
   *   // Test will pass even with ERROR/DATA_ERROR logs
   *   // But would still fail if WARN/FATAL logs appear
   * }
   * ```
   */
  fun logCheckOverrideAllow(vararg allowedLogLevels: LogLevel): LogCheckOverrideExtension =
    LogCheckOverrideExtension(allowedLogLevels.toSet())
}
