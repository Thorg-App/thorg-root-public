package com.asgard.core.exception.surface

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class SerializationExceptionTest :
  DescribeSpec({

    describe("constructor tests") {
      it("WHEN created with message and cause THEN message and cause are set") {
        val message = "message"
        val cause = RuntimeException()
        val exception = SerializationException(message, cause)
        exception.message shouldContain message
        exception.cause shouldBe cause
      }

      it("WHEN created with message THEN message is set") {
        val message = "message"
        val exception = SerializationException(message)
        exception.message shouldContain message
      }
    }
  })
