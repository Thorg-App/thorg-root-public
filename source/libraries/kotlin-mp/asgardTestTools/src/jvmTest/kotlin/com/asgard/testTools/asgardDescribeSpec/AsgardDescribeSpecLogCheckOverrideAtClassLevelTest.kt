package com.asgard.testTools.asgardDescribeSpec

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig

class AsgardDescribeSpecLogCheckOverrideAtClassLevelTest :
  AsgardDescribeSpec(
    {

      describe("AsgardDescribeSpecLogCheckOverrideTest") {
        it("[AsgardDescribeSpecLogCheckOverrideTest] - 1") {
          outFactory.getOutForClass(AsgardDescribeSpecLogCheckOverrideAtClassLevelTest::class).error(
            "this is an error",
          )
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig =
          AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove(
            logLevel = LogLevel.FATAL,
          ),
      ),
  )
