package com.asgard.core.threading

import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class AwaitableTest :
  AsgardDescribeSpec({

    describe("AwaitableTest") {
      describe("awaitOrFalse") {
        it("WHEN we await successfully") {
          val awaitable =
            object : Awaitable {
              override suspend fun _protectedAwait() {
                // No-op, simulating a successful await
              }
            }

          val result = awaitable.awaitOrFalse(1.seconds)
          result shouldBe true
        }

        it("WHEN we timeout while awaiting") {
          val awaitable =
            object : Awaitable {
              override suspend fun _protectedAwait() {
                // Simulate a long wait that exceeds the timeout
                kotlinx.coroutines.delay(2000)
              }
            }

          val result = awaitable.awaitOrFalse(10.milliseconds)
          result shouldBe false
        }
      }
    }
  })
