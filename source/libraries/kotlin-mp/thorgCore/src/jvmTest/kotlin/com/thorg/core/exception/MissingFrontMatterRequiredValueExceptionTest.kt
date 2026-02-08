package com.thorg.core.exception

import com.asgard.core.data.SerializableThrowable
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class MissingFrontMatterRequiredValueExceptionTest :
  DescribeSpec({

    describe("MissingFrontMatterRequiredValueException") {
      val exception =
        MissingFrontMatterRequiredValueException(
          "Missing required field",
          fieldName = "id",
          Val("testValue", ValType.STRING_USER_AGNOSTIC),
        )

      it("THEN message is set correctly") {
        exception.message shouldContain "Missing required field"
      }

      it("THEN fieldName is set correctly") {
        exception.fieldName shouldBe "id"
      }

      it("THEN values are set correctly") {
        exception.values.size shouldBe 1
        exception.values[0].value shouldBe "testValue"
      }

      it("THEN shouldOmitStackTraceFromLogging is true") {
        exception.shouldOmitStackTraceFromLogging shouldBe true
      }
    }

    describe("SerializableThrowable.fromThrowable with MissingFrontMatterRequiredValueException") {
      val exception =
        MissingFrontMatterRequiredValueException(
          "Front matter validation failed",
          fieldName = "id",
          Val("testValue", ValType.STRING_USER_AGNOSTIC),
        )
      val serializableThrowable = SerializableThrowable.fromThrowable(exception)

      it("THEN className is set correctly") {
        serializableThrowable.className shouldBe "com.thorg.core.exception.MissingFrontMatterRequiredValueException"
      }

      it("THEN message is set correctly") {
        serializableThrowable.message shouldContain "Front matter validation failed"
      }

      it("THEN stackTrace is omitted") {
        serializableThrowable.stackTrace shouldBe "[omitted]"
      }
    }

    describe("Multiple MissingFrontMatterRequiredValueException instances") {
      val exception1 = MissingFrontMatterRequiredValueException("Error 1", fieldName = "created")
      val exception2 =
        MissingFrontMatterRequiredValueException("Error 2", fieldName = "title", Val("field", ValType.STRING_USER_AGNOSTIC))

      it("THEN all instances have stack traces omitted") {
        val serializable1 = SerializableThrowable.fromThrowable(exception1)
        val serializable2 = SerializableThrowable.fromThrowable(exception2)

        serializable1.stackTrace shouldBe "[omitted]"
        serializable2.stackTrace shouldBe "[omitted]"
      }
    }
  })
