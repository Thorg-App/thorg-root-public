package com.asgard.testTools

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain

/**
 * Test that demonstrates how AsgardDescribeSpec auto-fails when an error is logged.
 *
 * This test verifies the auto-fail-on-error mechanism by directly testing
 * the [com.asgard.core.out.impl.for_tests.testout.TestOutManager.verifyNoLinesAtOrAbove]
 * method which is called by AsgardDescribeSpec's test lifecycle hooks.
 *
 * ### How auto-fail works
 * AsgardDescribeSpec uses [AsgardDescribeSpecConfig.afterTestLogLevelVerifyConfig] to
 * configure automatic verification after each test. When configured with
 * [AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove], it calls
 * [testOutManager.verifyNoLinesAtOrAbove] which throws if any lines at or above
 * the threshold level were logged.
 */
class AsgardDescribeSpec__AutoFailOnError__Test :
  AsgardDescribeSpec(
    {
      describe("AsgardDescribeSpec auto-fail on error mechanism") {
        val out = outFactory.getOutForClass(AsgardDescribeSpec__AutoFailOnError__Test::class)

        describe("GIVEN error logged via out.error") {
          it("WHEN verifyNoLinesAtOrAbove(ERROR) is called THEN it should throw") {
            // GIVEN: Clear any previous lines and log an error
            testOutManager.clearAccumulatedLines()
            out.error("test-error-that-should-cause-failure")

            // WHEN/THEN: Verification should throw
            val exception =
              shouldThrow<Exception> {
                testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)
              }

            // Verify the exception message contains useful information
            // The exception message contains the log level and a reference to a dump file
            exception.message shouldContain "ERROR"
            exception.message shouldContain "offending_log_levels"

            // Clear for next test
            testOutManager.clearAccumulatedLines()
          }
        }

        describe("GIVEN warning logged via out.warn") {
          it("WHEN verifyNoLinesAtOrAbove(WARN) is called THEN it should throw") {
            testOutManager.clearAccumulatedLines()
            out.warn("test-warning-that-should-cause-failure")

            val exception =
              shouldThrow<Exception> {
                testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
              }

            // The exception message contains the log level and a reference to a dump file
            exception.message shouldContain "WARN"
            exception.message shouldContain "offending_log_levels"

            testOutManager.clearAccumulatedLines()
          }

          it("WHEN verifyNoLinesAtOrAbove(ERROR) is called THEN it should pass (WARN is below ERROR)") {
            testOutManager.clearAccumulatedLines()
            out.warn("test-warning-below-error-threshold")

            // Should NOT throw because WARN is below ERROR threshold
            testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)

            testOutManager.clearAccumulatedLines()
          }
        }

        describe("GIVEN only info logged via out.info") {
          it("WHEN verifyNoLinesAtOrAbove(ERROR) is called THEN it should pass") {
            testOutManager.clearAccumulatedLines()
            out.info("test-info-should-not-cause-failure")

            // Should NOT throw because INFO is below ERROR threshold
            testOutManager.verifyNoLinesAtOrAbove(LogLevel.ERROR)

            testOutManager.clearAccumulatedLines()
          }

          it("WHEN verifyNoLinesAtOrAbove(WARN) is called THEN it should pass") {
            testOutManager.clearAccumulatedLines()
            out.info("test-info-should-not-cause-failure")

            // Should NOT throw because INFO is below WARN threshold
            testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)

            testOutManager.clearAccumulatedLines()
          }
        }

        describe("GIVEN multiple log levels") {
          it("WHEN ERROR and WARN logged and verifyNoLinesAtOrAbove(WARN) called THEN exception mentions both") {
            testOutManager.clearAccumulatedLines()
            out.warn("warn-message")
            out.error("error-message")

            val exception =
              shouldThrow<Exception> {
                testOutManager.verifyNoLinesAtOrAbove(LogLevel.WARN)
              }

            exception.message shouldContain "WARN"
            exception.message shouldContain "ERROR"

            testOutManager.clearAccumulatedLines()
          }
        }
      }
    },
    AsgardDescribeSpecConfig(
      // Disable auto-verify so we can manually test the verification mechanism
      afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DontAutoVerify,
      // Auto-clear is handled manually in tests
      autoClearOutLinesAfterTest = false,
    ),
  )
