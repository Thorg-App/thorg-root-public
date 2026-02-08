package com.asgard.testTools.describe_spec

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.LogLevel
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.core.out.impl.for_tests.testout.TestOutManagerStatic
import kotlin.reflect.KClass

/**
 * Configuration of [[AsgardDescribeSpec]].
 * [AsgardDescribeSpecConfig](thorg://notes/bp87a3yi0jjwtnchweq7kdx)
 *
 * @param shouldDumpOutLinesOnTestError If true, then on failure the out-lines will be dumped
 *        to a file, and the test error message will contain the file path of dumped out-lines.
 *        (Default: true). It could make sense to turn this off in unit tests when you want
 *        a more focused exception stack traces and don't care about the out-lines.
 *
 * @param afterTestLogLevelVerifyConfig refer to [[AfterTestLogLevelVerifyConfig]] for more details.
 *
 * @param autoClearOutLinesAfterTest Defaults to FALSE so that when the failure happens we have the
 *        context from the 'describe' blocks that were executed. When this is false, after
 *        the first 'it' block succeeds, we loose the context of the previous 'describe' blocks.
 *        They out lines will still be auto cleared after each spec, meaning WHEN the entire
 *        AsgardDescribeSpec ends.
 *        If true, then after each test the accumulated out-lines will be cleared.
 *        [autoClearOutLinesAfterTest](thorg://notes/8ykbhmsrff3cersiqqtbjno)
 *
 * @param overrideLogLevelProvider Allows you to override the log level provider for the
 *                                 out-lines for this spec.
 *
 * @param shouldStopOnFirstFailure If true, then after the first test failure the subsequent tests
 *                                will be ignored in THIS spec. Default: false.
 *
 * @param enableStructuredTestReporter If true, writes a structured test report after the spec completes:
 *        committable markdown to `test-results/{SpecClassName}.test.result.md` (YAML frontmatter + clean body),
 *        and gitignored JSON to `test-results/.out/{SpecClassName}.test.result.json` (full machine-readable data).
 *        Default: false (opt-in).
 *
 *        Example usage:
 *        ```kotlin
 *        class MyTest : AsgardDescribeSpec(
 *          config = AsgardDescribeSpecConfig(enableStructuredTestReporter = true)
 *        ) { ... }
 *        ```
 */
@AnchorPoint("anchor_point.NIf4O1wDRHHp6F6tJH1fsCO0")
data class AsgardDescribeSpecConfig(
  val shouldDumpOutLinesOnTestError: Boolean = true,
  val afterTestLogLevelVerifyConfig: AfterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DEFAULT,
  @AnchorPoint("anchor_point.8ykbhmsrff3cersiqqtbjno")
  val autoClearOutLinesAfterTest: Boolean = false,
  val overrideLogLevelProvider: LogLevelProvider? = null,
  val shouldStopOnFirstFailure: Boolean = false,
  val testOutManager: TestOutManager = TestOutManagerStatic.getInstance(),
  val enableStructuredTestReporter: Boolean = true,
) {
  companion object {
    val FOR_INTEG_TEST =
      AsgardDescribeSpecConfig(
        /**
         * Override default to TRUE (stop on first failure) for integ tests.
         *
         * ### Why we stop on first failure in the spec in integ testing?
         * We do not clear out lines after each test to have the describe blocks out lines context
         * to be available upon test failure (See [AsgardDescribeSpecConfig.autoClearOutLinesAfterTest]).
         *
         * We do clear the outlines when we get the failure. (We have to clear them to avoid successful
         * tests ending up failing due to the accumulated DATA_ERROR+ out-lines).
         *
         * The issue then with not stopping on first failure is that the 2nd test that fails is very
         * likely to be missing the context of the describe blocks that were essential to its context.
         * Making the log messages look completely useless. While making the test failure with useful
         * log messages hard to find.
         *
         * Therefore, while it's a tradeoff to stop entire spec test on first failure,
         * and not seeing any other failures in that spec. The tradeoff is deemed worth it, to
         * make it easier to dive deep into that failure that occurred.
         * */
        shouldStopOnFirstFailure = true,
        overrideLogLevelProvider = LogLevelProvider.DEBUG,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR),
      )

    val FOR_LOAD_TEST =
      AsgardDescribeSpecConfig(
        shouldStopOnFirstFailure = true,
        /** Load tests can generate alot of logs hence, by default we don't want to accumulate
         *  them without clearing them out. Therefore, setting default to auto clear.  */
        autoClearOutLinesAfterTest = true,
        overrideLogLevelProvider = LogLevelProvider.INFO,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR),
      )

    val FOR_ENDURANCE_TEST =
      AsgardDescribeSpecConfig(
        shouldStopOnFirstFailure = true,
        /**
         * Endurance tests are the most noisy tests we can have log wise. Hence, by default for
         * endurance tests we will only log INFO_HIGHLIGHT level logging, so that we can still
         * output some information, but typical info logs are left out. */
        overrideLogLevelProvider = LogLevelProvider.INFO_HIGHLIGHT,
        /** Endurance tests can generate alot of logs hence, by default we don't want to accumulate
         *  them without clearing them out (as there is a higher chance of running out of memory).
         *  Therefore, setting default to auto clear.  */
        autoClearOutLinesAfterTest = true,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR),
      )
  }
}

/**
 * This is configuration for retryable tests such as 'itWithRetry'.
 *
 * @param maxTestAttemptCount max number of times a test can be tried.
 * Note retries will only happen if exception is of type [[retryableExceptions]].
 * This value includes initial try and retries. So if you set this to 2,
 * that means at most 1 retry.
 *
 * No default is provided to force test configurations to set this value.
 * @param retryableExceptions which exceptions allow test retry.*/
data class RetryableTestConfig(
  val maxTestAttemptCount: Int,
  val retryableExceptions: List<KClass<out Throwable>>,
)

/** OutVerifySetting sets whether we verify output lines after each test.
 *
 *  When [[VerifyNoLinesAtOrAbove]] is set we will verify that there are no
 *  [[OutDataLine]]s in the accumulator of [[LogLevel]] at or above.
 *
 *  When [[DontAutoVerify]] is set we won't verify.
 *
 *  */
sealed class AfterTestLogLevelVerifyConfig(
  val autoVerifyNoOutLinesAtOrAbove: LogLevel?,
) {
  companion object {
    val DEFAULT = VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR)
    val WARN_AND_ABOVE = VerifyNoLinesAtOrAbove(LogLevel.WARN)
    val ERROR_AND_ABOVE = VerifyNoLinesAtOrAbove(LogLevel.ERROR)

    val DONT_VERIFY = DontAutoVerify
  }

  /**
   * @param logLevel After each test it will verify that there are no out-lines
   *                 at or above the given log level. */
  data class VerifyNoLinesAtOrAbove(
    private val logLevel: LogLevel,
  ) : AfterTestLogLevelVerifyConfig(autoVerifyNoOutLinesAtOrAbove = logLevel) {
    companion object {
      val DATA_ERROR = VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR)
    }
  }

  data object DontAutoVerify : AfterTestLogLevelVerifyConfig(autoVerifyNoOutLinesAtOrAbove = null)
}
