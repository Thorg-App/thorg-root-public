package com.asgard.testTools

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.string.shouldContain

class TestEnvHelperTest :
  DescribeSpec({

    describe("getEnvVariableOrThrow") {
      it("WHEN env variable not set THEN throw") {
        val exception =
          shouldThrow<RuntimeException> {
            TestEnvVarUtil.getEnvVariableOrThrow("I_DONT_EXIST")
          }

        exception.message shouldContain "I_DONT_EXIST"
      }
    }
  })
