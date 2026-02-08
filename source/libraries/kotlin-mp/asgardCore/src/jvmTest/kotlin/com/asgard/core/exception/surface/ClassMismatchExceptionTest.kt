package com.asgard.core.exception.surface

import com.asgard.core.data.value.MessageWithValues
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

class ClassMismatchExceptionTest :
  DescribeSpec({

    describe("code coverage") {
      it("constructor") {
        val exception = ClassMismatchException(MessageWithValues("test-msg"))
        exception shouldNotBe null

        exception.message shouldContain "test-msg"
      }
    }
  })
