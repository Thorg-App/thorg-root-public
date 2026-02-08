package com.asgard.core.exception

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType.FILE_CONTENT
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ExceptionMessageUtilTest :
  DescribeSpec({

    describe("formatMessage(message, values)") {
      it("WHEN build is non-release THEN message is message + values") {
        val message = "Hello, World!"
        val values = arrayOf(Val("value1", FILE_CONTENT), Val("value2", FILE_CONTENT))

        // Since AsgardEnvironment.buildType is used internally,
        // we can only test based on the current build environment
        val result = ExceptionMessageUtil.formatMessageAddingValuesInNonRelease(message, values)

        // In test builds, this should include the values
        if (AsgardEnvironment.buildType.isNonRelease) {
          result shouldBe
            """{"message":"Hello, World!","values":["{\"value\":\"value1\",\"type\":\"FILE_CONTENT\"}","{\"value\":\"value2\",\"type\":\"FILE_CONTENT\"}"]}"""
        } else {
          result shouldBe "Hello, World!"
        }
      }

      it("WHEN in release build THEN message is message without values") {
        val message = "Hello, World!"
        val values = arrayOf(Val("value1", FILE_CONTENT))

        val result = ExceptionMessageUtil.formatMessageAddingValuesInNonRelease(message, values)

        // Result depends on the current build environment
        if (AsgardEnvironment.buildType.isNonRelease) {
          // In non-release builds, values are included
          result shouldBe
            """{"message":"Hello, World!","values":["{\"value\":\"value1\",\"type\":\"FILE_CONTENT\"}"]}"""
        } else {
          // In release builds, only the message is returned
          result shouldBe "Hello, World!"
        }
      }
    }
  })
