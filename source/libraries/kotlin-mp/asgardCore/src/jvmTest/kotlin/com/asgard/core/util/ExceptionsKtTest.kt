package com.asgard.core.util

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

data class ExceptionHolder(
  val stackTrace: String,
)

class ExceptionsKtTest :
  DescribeSpec({

    describe("getStackTraceAsString") {
      it("should serialize and deserialize the stack trace as a JSON field using ExceptionHolder") {
        // Given
        val throwable = generateException()
        val stackTraceString = getStackTraceAsString(throwable)
        val exceptionHolder = ExceptionHolder(stackTraceString)

        // When: Serialize the ExceptionHolder to JSON
        val objectMapper = jacksonObjectMapper()
        val json = objectMapper.writeValueAsString(exceptionHolder)

        // Then: Deserialize the JSON back to an ExceptionHolder
        val deserializedExceptionHolder: ExceptionHolder = objectMapper.readValue(json)
        val deserializedStackTraceString = deserializedExceptionHolder.stackTrace

        // Verify
        deserializedStackTraceString shouldBe stackTraceString
        deserializedStackTraceString shouldContain "functionL1"
        deserializedStackTraceString shouldContain "functionL2"
        deserializedStackTraceString shouldContain "functionL3"
      }
    }
  })

// Helper function to create a nested exception
fun generateException(): Throwable =
  try {
    functionL1()
    throw RuntimeException("Should not reach here")
  } catch (e: RuntimeException) {
    e
  }

fun functionL1() {
  functionL2()
}

fun functionL2() {
  functionL3()
}

fun functionL3(): Unit = throw RuntimeException("Test Exception")
