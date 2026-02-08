package com.asgard.core.util

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain

fun dummyCallerOne() {
  dummyCallerTwo()
}

fun dummyCallerTwo() {
  val stackTraceRetriever = getStackTraceRetriever()
  val stackTrace = stackTraceRetriever.getStackTrace()
  val methodNames = stackTrace.map { it.methodName }

  methodNames.shouldContain("dummyCallerTwo")
  methodNames.shouldContain("dummyCallerOne")
}

class StackTraceRetrieverImplTest :
  AsgardDescribeSpec({

    describe("StackTraceRetriever JVM implementation") {

      it("should correctly retrieve the stack trace excluding the retriever class") {
        dummyCallerOne()
      }

      it("should exclude the getStackTrace method from the stack trace") {
        // Arrange
        val stackTraceRetriever = getStackTraceRetriever()
        val stackTrace = stackTraceRetriever.getStackTrace()

        // Assert
        stackTrace.map { it.methodName } shouldNotContain "getStackTrace"
      }
    }
  })
