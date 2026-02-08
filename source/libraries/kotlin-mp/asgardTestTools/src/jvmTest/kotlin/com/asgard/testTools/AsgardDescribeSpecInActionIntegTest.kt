package com.asgard.testTools

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.common.ExperimentalKotest

private class ExampleClass(
  outFactory: OutFactory,
) {
  val out = outFactory.getOutForClass(ExampleClass::class)

  suspend fun exampleFunction(msg: String) {
    out.info("ExampleClass.exampleFunction", Val("msg", ValType.STRING_USER_AGNOSTIC))
  }
}

@OptIn(ExperimentalKotest::class)
class AsgardDescribeSpecInActionIntegTest :
  AsgardDescribeSpec(
    {
      val out = outFactory.getOutForClass(AsgardDescribeSpecInActionIntegTest::class)

      describe("describe-1").config(isIntegTestEnabled()) {
        val exampleClass = ExampleClass(outFactory)

        out.info("describe-1 has initialized")

        it("it-1-a") {
          exampleClass.exampleFunction("it-1-a__msg-1")
          exampleClass.exampleFunction("it-1-a__msg-2")
        }
      }

      describe("describe-2").config(isIntegTestEnabled()) {
        out.info("describe-2 has initialized")

        val exampleClass = ExampleClass(outFactory)

        it("it-2-a") {
          exampleClass.exampleFunction("it-2-a__msg-3")
          exampleClass.exampleFunction("it-2-a__msg-4")

          /*
          Uncomment one of the lines to let the test fail to see how AsgardDescribeSpec
          outputs out messages to a temporary file:*/

          // 1 shouldBe 2
          // throw Throwable("hi")
        }
      }

      describe("describe-3 with a WARN") {
        out.info("describe-3 has initialized")

        it("it-3-a") {
          // out.warn("This is a warning")
        }
      }
    },
    AsgardDescribeSpecConfig(
      afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.WARN),
      autoClearOutLinesAfterTest = false,
    ),
  )
