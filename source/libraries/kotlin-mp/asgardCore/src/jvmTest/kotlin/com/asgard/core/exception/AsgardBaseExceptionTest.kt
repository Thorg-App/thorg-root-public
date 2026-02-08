package com.asgard.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldInclude

class AsgardBaseExceptionTest :
  DescribeSpec({

    describe("constructor(message, values)") {
      val message = "Hello, World!"
      val values = listOf(Val("hi.txt", ValType.FILE_NAME))
      val messageWithValues = MessageWithValues(message, values)
      val asgardBaseException = AsgardBaseException(messageWithValues)

      it("THEN message is message") {
        asgardBaseException.message shouldInclude message
      }

      it("THEN values is values") {
        asgardBaseException.values shouldBe values
      }
    }

    describe("constructor(messageWithValues)") {
      val message = "Hello, World!"
      val values = listOf(Val("hi.txt", ValType.FILE_NAME))
      val messageWithValues = MessageWithValues(message, values)
      val asgardBaseException = AsgardBaseException(messageWithValues)

      it("THEN message is message") {
        asgardBaseException.message shouldInclude message
      }

      it("THEN values is values") {
        asgardBaseException.values shouldBe values
      }
    }

    describe("constructor(message: String, cause: Throwable, vararg values: Val)") {
      val message = "Hello, World!"
      val values = listOf(Val("hi.txt", ValType.FILE_NAME))
      val throwable = Throwable("some message")
      val asgardBaseException = AsgardBaseException(message, throwable, *values.toTypedArray())

      it("THEN message is message") {
        asgardBaseException.message shouldInclude message
      }

      it("THEN cause is throwable") {
        asgardBaseException.cause shouldBe throwable
      }

      it("THEN values is values") {
        asgardBaseException.values shouldBe values
      }
    }

    describe("constructor(messageWithValues: MessageWithValues, cause: Throwable)") {
      val message = "Hello, World!"
      val values = listOf(Val("hi.txt", ValType.FILE_NAME))
      val throwable = Throwable("some message")
      val messageWithValues = MessageWithValues(message, values)
      val asgardBaseException = AsgardBaseException(messageWithValues, throwable)

      it("THEN message is message") {
        asgardBaseException.message shouldInclude message
      }

      it("THEN cause is throwable") {
        asgardBaseException.cause shouldBe throwable
      }

      it("THEN values is values") {
        asgardBaseException.values shouldBe values
      }
    }

    describe("constructor(throwable)") {
      val throwable = Throwable("some message")
      val asgardBaseException = AsgardBaseException(throwable)

      it("THEN message is throwable message") {
        asgardBaseException.message shouldContain "some message"
      }

      it("THEN cause is throwable") {
        asgardBaseException.cause shouldBe throwable
      }

      it("THEN values is empty") {
        asgardBaseException.values shouldBe emptyList()
      }
    }

    describe("shouldOmitStackTraceFromLogging") {
      it("THEN default value is false") {
        val exception = AsgardBaseException("test message")
        exception.shouldOmitStackTraceFromLogging shouldBe false
      }

      it("THEN subclass can override to true") {
        class TestExceptionWithOmittedStackTrace(
          message: String,
        ) : AsgardBaseException(message) {
          override val shouldOmitStackTraceFromLogging: Boolean = true
        }

        val exception = TestExceptionWithOmittedStackTrace("test message")
        exception.shouldOmitStackTraceFromLogging shouldBe true
      }

      it("THEN subclass can keep default false") {
        class TestExceptionWithDefaultStackTrace(
          message: String,
        ) : AsgardBaseException(message)

        val exception = TestExceptionWithDefaultStackTrace("test message")
        exception.shouldOmitStackTraceFromLogging shouldBe false
      }
    }
  })
