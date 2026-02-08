package com.asgard.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class NonRetryableExceptionTest :
  DescribeSpec({

    describe("ctor message with values") {
      it("should have the correct message and values") {
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        val nonRetryableException = NonRetryableException(MessageWithValues(message, values))
        nonRetryableException.message shouldContain message
        nonRetryableException.values shouldBe values
      }
    }

    describe("ctor(messageWithValues: MessageWithValues, cause: Throwable)") {
      it("should have the correct message and values") {
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        val cause = RuntimeException("Something went wrong")
        val nonRetryableException = NonRetryableException(MessageWithValues(message, values), cause)
        nonRetryableException.message shouldContain message
        nonRetryableException.values shouldBe values
        nonRetryableException.cause shouldBe cause
      }
    }
  })
