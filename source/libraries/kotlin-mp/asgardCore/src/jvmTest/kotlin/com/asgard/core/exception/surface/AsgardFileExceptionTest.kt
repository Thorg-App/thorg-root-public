package com.asgard.core.exception.surface

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class AsgardFileExceptionTest :
  DescribeSpec({

    describe("ctor with values") {
      it("should have the correct message and values") {
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        val asgardFileException = AsgardFileException(message, *values.toTypedArray())
        asgardFileException.message shouldContain message
        asgardFileException.values shouldBe values
      }
    }

    describe("ctor with values and throwable") {
      it("should have the correct message, values, and throwable") {
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        val throwable = Throwable("Hello, World!")
        val asgardFileException = AsgardFileException(message, throwable, *values.toTypedArray())
        asgardFileException.message shouldContain message
        asgardFileException.values shouldBe values
        asgardFileException.cause shouldBe throwable
      }
    }
  })
