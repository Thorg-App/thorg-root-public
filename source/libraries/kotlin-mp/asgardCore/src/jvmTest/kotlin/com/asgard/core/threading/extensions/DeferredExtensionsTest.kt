package com.asgard.core.threading.extensions

import com.asgard.core.data.value.ValType
import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async

class DeferredExtensionsTest :
  AsgardDescribeSpec(
    config = AsgardDescribeSpecConfig(autoClearOutLinesAfterTest = true),
  ) {
  init {
    describe("awaitCatching") {

      describe("GIVEN a successful Deferred") {
        it("WHEN awaitCatching is called THEN returns success result") {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val deferred = CoroutineScope(Dispatchers.Default).async { "test_result" }

          val result = deferred.awaitCatching(out)

          result.isSuccess shouldBe true
          result.getOrNull() shouldBe "test_result"
        }
      }

      describe("GIVEN a Deferred that throws a non-cancellation exception") {
        it("WHEN awaitCatching is called THEN returns failure result and logs warning").config(
          extensions = listOf(logCheckOverrideAllow(LogLevel.WARN)),
        ) {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val testException = RuntimeException("test exception")
          val deferred = CoroutineScope(Dispatchers.Default).async<String> { throw testException }

          val result = deferred.awaitCatching(out)

          result.isFailure shouldBe true
          result.exceptionOrNull() shouldBe testException

          val outLines = getOutLines()
          val warningLines = outLines.filter { it.logLevel.name == "WARN" }
          warningLines.size shouldBe 1
          warningLines[0].message shouldBe "awaitCatching caught exception, returning Result.failure"
        }
      }

      describe("GIVEN a Deferred that is cancelled") {
        it("WHEN awaitCatching is called THEN rethrows CancellationException and logs info") {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val deferred =
            CoroutineScope(Dispatchers.Default).async<String> {
              throw CancellationException("test cancellation")
            }

          var caughtException: Exception? = null
          try {
            deferred.awaitCatching(out)
          } catch (e: CancellationException) {
            caughtException = e
          }

          caughtException?.message shouldBe "test cancellation"

          val outLines = getOutLines()
          val infoLines = outLines.filter { it.logLevel.name == "INFO" && it.message == "awaitCatching__got-cancel-exception" }
          infoLines.size shouldBe 1
          infoLines[0].message shouldBe "awaitCatching__got-cancel-exception"
        }
      }

      describe("GIVEN a Deferred with whatAreWeWaitingFor parameter") {
        it("WHEN non-cancellation exception occurs THEN includes description in warning message").config(
          extensions = listOf(logCheckOverrideAllow(LogLevel.WARN)),
        ) {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val testException = RuntimeException("test exception")
          val deferred = CoroutineScope(Dispatchers.Default).async<String> { throw testException }

          val result = deferred.awaitCatching(out, "user data processing")

          result.isFailure shouldBe true

          val outLines = getOutLines()
          val warningLines = outLines.filter { it.logLevel.name == "WARN" }
          warningLines.size shouldBe 1
          warningLines[0].message shouldBe
            "awaitCatching caught exception (while waiting for [user data processing]), returning Result.failure"
        }

        it("WHEN cancellation occurs THEN includes description in info message") {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val deferred =
            CoroutineScope(Dispatchers.Default).async<String> {
              throw CancellationException("test cancellation")
            }

          var caughtException: Exception? = null
          try {
            deferred.awaitCatching(out, "user data processing")
          } catch (e: CancellationException) {
            caughtException = e
          }

          caughtException?.message shouldBe "test cancellation"

          val outLines = getOutLines()
          val infoLines =
            outLines.filter {
              it.logLevel.name == "INFO" &&
                it.message == "user data processing__awaitCatching__got-cancel-exception"
            }
          infoLines.size shouldBe 1
          infoLines[0].message shouldBe "user data processing__awaitCatching__got-cancel-exception"
        }
      }

      describe("GIVEN exception logging verification") {
        it("WHEN non-cancellation exception occurs THEN logs exception with proper ValType").config(
          extensions = listOf(logCheckOverrideAllow(LogLevel.WARN)),
        ) {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val testException = RuntimeException("test exception")
          val deferred = CoroutineScope(Dispatchers.Default).async<String> { throw testException }

          deferred.awaitCatching(out)

          val outLines = getOutLines()
          val warningLines = outLines.filter { it.logLevel.name == "WARN" }
          warningLines.size shouldBe 1

          val exceptionVal = warningLines[0].values.find { it.valType == ValType.THROWABLE_KT }
          exceptionVal?.value shouldBe testException
        }

        it("WHEN cancellation occurs THEN logs exception with proper ValType") {
          val out = outFactory.getOutForClass(DeferredExtensionsTest::class)
          val cancellationException = CancellationException("test cancellation")
          val deferred = CoroutineScope(Dispatchers.Default).async<String> { throw cancellationException }

          var caughtException: Exception? = null
          try {
            deferred.awaitCatching(out)
          } catch (e: CancellationException) {
            caughtException = e
          }

          val outLines = getOutLines()
          val infoLines = outLines.filter { it.logLevel.name == "INFO" && it.message == "awaitCatching__got-cancel-exception" }
          infoLines.size shouldBe 1

          val exceptionVal = infoLines[0].values.find { it.valType == ValType.THROWABLE_KT }
          exceptionVal?.value shouldBe cancellationException
        }
      }
    }
  }
}
