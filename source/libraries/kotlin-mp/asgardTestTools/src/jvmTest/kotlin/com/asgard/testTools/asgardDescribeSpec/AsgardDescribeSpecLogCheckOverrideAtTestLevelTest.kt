package com.asgard.testTools.asgardDescribeSpec

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig

class AsgardDescribeSpecLogCheckOverrideAtTestLevelTest :
  AsgardDescribeSpec(
    {

      describe("AsgardDescribeSpecLogCheckOverrideAtTestLevelTest") {
        val out = outFactory.getOutForClass(AsgardDescribeSpecLogCheckOverrideAtTestLevelTest::class)

        it("this would fail without log override").config(
          extensions = listOf(logCheckOverrideAllow(LogLevel.DATA_ERROR)),
        ) {
          out.dataError("this is a data error that should normally fail the test")
        }

        it("this should pass with error log override").config(
          extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR)),
        ) {
          out.error("error that should normally fail the test")
        }

        it("testing that afterward we pass normally") {
          out.info("info, should pass after test that logged overridden error")
        }

        it("should allow multiple log levels when specified").config(
          extensions =
            listOf(
              logCheckOverrideAllow(
                LogLevel.ERROR,
                LogLevel.WARN,
                LogLevel.DATA_ERROR,
              ),
            ),
        ) {
          out.error("this error is allowed")
          out.warn("this warn is allowed")
          out.dataError("this data error is allowed")
        }

        // change to describe to un-ignore. These are failing tests hence require manual checks.
        xdescribe("Tests that should fail - ignored to prevent build failure") {
          it("this should fail if ERROR is logged but only WARN is allowed").config(
            extensions = listOf(logCheckOverrideAllow(LogLevel.WARN)),
          ) {
            // This should fail because ERROR is not in allowed set [WARN]
            out.error("error should fail")
          }

          it("this should fail if WARN is logged but only ERROR is allowed").config(
            extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR)),
          ) {
            // This should fail because WARN is not in allowed set [ERROR]
            out.warn("WARN should fail")
          }

          it("this should fail if ERROR is logged WITHOUT overrides") {
            // This should fail due to default log level verification
            out.error("error would fail")
          }
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        // Override the new default to ensure logs are cleared after each test
        autoClearOutLinesAfterTest = true,
      ),
  )
