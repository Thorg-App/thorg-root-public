package com.asgard.testTools.asgardDescribeSpec

import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

/**
 * Tests for [AsgardDescribeSpec.verifyAndClearLogs] method.
 *
 * Key behavior: Logs must ALWAYS be cleared, even if verification throws an error.
 * This is critical for preventing memory leaks in endurance tests.
 */
class AsgardDescribeSpec__VerifyAndClearLogs__Test :
  AsgardDescribeSpec(
    {
      describe("verifyAndClearLogs()") {
        val out = outFactory.getOutForClass(AsgardDescribeSpec__VerifyAndClearLogs__Test::class)

        describe("GIVEN config with VerifyNoLinesAtOrAbove(DATA_ERROR)") {

          describe("WHEN issue logs are present") {
            it("THEN throws AssertionError AND clears logs (try/finally behavior)") {
              // Setup: Log an error that should trigger verification failure
              out.dataError("test error that should fail verification")

              // Verify there are lines before
              anyOutLinesAtOrAbove(LogLevel.DATA_ERROR) shouldBe true

              // Act: Should throw due to DATA_ERROR log
              shouldThrow<AsgardVerifyException> {
                verifyAndClearLogs()
              }

              // Assert: Logs should be cleared even after error (try/finally)
              anyOutLinesAtOrAbove(LogLevel.DEBUG) shouldBe false
            }
          }

          describe("WHEN only clean logs are present") {
            it("THEN succeeds AND clears logs") {
              // Setup: Log only INFO level
              out.info("info log - should not trigger failure")

              // Act: Should succeed
              verifyAndClearLogs()

              // Assert: Logs should be cleared
              anyOutLinesAtOrAbove(LogLevel.DEBUG) shouldBe false
            }
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        autoClearOutLinesAfterTest = true,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove(LogLevel.DATA_ERROR),
      ),
  )

/**
 * Tests verifyAndClearLogs with DontAutoVerify config.
 */
class AsgardDescribeSpec__VerifyAndClearLogs__DontVerify__Test :
  AsgardDescribeSpec(
    {
      describe("verifyAndClearLogs() with DontAutoVerify config") {
        val out = outFactory.getOutForClass(AsgardDescribeSpec__VerifyAndClearLogs__DontVerify__Test::class)

        it("GIVEN issue logs present THEN does NOT throw AND clears logs") {
          // Setup: Log an error
          out.dataError("this error should NOT trigger failure with DontAutoVerify")

          // Verify there are lines before
          anyOutLinesAtOrAbove(LogLevel.DATA_ERROR) shouldBe true

          // Act: Should NOT throw because config is DontAutoVerify
          verifyAndClearLogs()

          // Assert: Logs should be cleared
          anyOutLinesAtOrAbove(LogLevel.DEBUG) shouldBe false
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        autoClearOutLinesAfterTest = true,
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DontAutoVerify,
      ),
  )
