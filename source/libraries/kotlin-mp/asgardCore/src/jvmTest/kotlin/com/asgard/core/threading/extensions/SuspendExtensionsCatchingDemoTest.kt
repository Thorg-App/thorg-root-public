package com.asgard.core.threading.extensions

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.instanceOf
import kotlinx.coroutines.CancellationException

class SuspendExtensionsCatchingDemoTest :
  AsgardDescribeSpec({

    describe("catching extension") {
      it("executes block successfully when no exception") {
        var executed = false

        suspend {
          executed = true
        }.catching { }

        executed shouldBe true
      }

      it("catches exception and calls error handler") {
        var errorCaught = false

        suspend {
          throw IllegalStateException("Test error")
        }.catching { e ->
          errorCaught = true
          e.message shouldBe "Test error"
        }

        errorCaught shouldBe true
      }

      it("rethrows if error handler throws exception") {
        val exception =
          shouldThrow<RuntimeException> {
            suspend {
              throw IllegalStateException("Test error")
            }.catching { e ->
              throw RuntimeException("Handler failed: ${e.message}", e)
            }
          }

        exception.message shouldBe "Handler failed: Test error"
        exception.cause shouldBe instanceOf<IllegalStateException>()
        exception.cause?.message shouldBe "Test error"
      }

      it("rethrows CancellationException") {
        shouldThrow<CancellationException> {
          suspend {
            throw CancellationException("Cancelled")
          }.catching { }
        }
      }
    }
  })
