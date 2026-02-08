package com.asgard.core.threading.extensions

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.instanceOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest

class SuspendExtensionsCatchingReturnsDemoTest :
  AsgardDescribeSpec({

    describe("catchingReturns extension") {
      it("returns value when no exception") {
        runTest {
          val result =
            suspend {
              "success"
            }.catchingReturns { "fallback" }

          result shouldBe "success"
        }
      }

      it("returns fallback value when exception occurs") {
        runTest {
          val result =
            suspend {
              throw IllegalStateException("Test error")
            }.catchingReturns { e ->
              "fallback-${e.message}"
            }

          result shouldBe "fallback-Test error"
        }
      }

      it("rethrows if error handler throws exception") {
        val exception =
          shouldThrow<RuntimeException> {
            runTest {
              suspend {
                throw IllegalStateException("Test error")
              }.catchingReturns { e ->
                throw RuntimeException("Handler failed: ${e.message}", e)
              }
            }
          }

        exception.message shouldBe "Handler failed: Test error"
        exception.cause shouldBe instanceOf<IllegalStateException>()
        exception.cause?.message shouldBe "Test error"
      }

      it("rethrows CancellationException") {
        shouldThrow<CancellationException> {
          runTest {
            suspend {
              throw CancellationException("Cancelled")
            }.catchingReturns { "fallback" }
          }
        }
      }
    }
  })
