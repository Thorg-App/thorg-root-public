package com.asgard.core.retry

import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.util.time.FakeTimeProvider
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

class TestException : AsgardBaseException("Test failure")

@OptIn(ExperimentalKotest::class)
class RetryableOperationTest :
  AsgardDescribeSpec({

    describe("RetryableOperation integration tests").config(enabledIf = { isIntegTestEnabled() }) {

      beforeEach {
        testOutManager.clearAccumulatedLines()
      }

      describe("GIVEN a successful operation") {
        it("WHEN executed THEN should succeed without retry") {
          val outFactory = outFactory
          val out = outFactory.getOutForClass(RetryableOperationTest::class)
          val fakeTimeProvider = FakeTimeProvider()
          var executionCount = 0

          val retryableOperation =
            RetryableOperation<String>(
              operation = { input ->
                executionCount++
              },
              out = out,
              operationName = "test-operation",
              inputValType = ValType.STRING_USER_AGNOSTIC,
              retryDelayMs = 100,
              timeProvider = fakeTimeProvider,
            )

          retryableOperation.execute("test-input")

          executionCount shouldBe 1
          testOutManager.accumulatedLines().size shouldBe 0
        }
      }

      describe("GIVEN an operation that fails once then succeeds") {
        it("WHEN executed THEN should retry once and succeed") {
          val outFactory = outFactory
          val out = outFactory.getOutForClass(RetryableOperationTest::class)
          val fakeTimeProvider = FakeTimeProvider()
          var executionCount = 0

          val retryableOperation =
            RetryableOperation<String>(
              operation = { input ->
                executionCount++
                if (executionCount == 1) {
                  throw TestException()
                }
              },
              out = out,
              operationName = "failing-operation",
              inputValType = ValType.STRING_USER_AGNOSTIC,
              retryDelayMs = 200,
              timeProvider = fakeTimeProvider,
            )

          // Execute in async context so we can control time advancement
          val job =
            async {
              retryableOperation.execute("test-input")
            }

          // Advance time to complete the delay
          fakeTimeProvider.advanceTime(200)

          withTimeout(1.seconds) {
            job.await()
          }

          executionCount shouldBe 2

          // Verify debug log was written
          val logLines = testOutManager.accumulatedLines()
          logLines.size shouldBe 1
          logLines[0].message shouldBe "[failing-operation] failed, retrying once"
        }
      }

      describe("GIVEN an operation that fails twice") {
        it("WHEN executed THEN should fail after one retry") {
          val outFactory = outFactory
          val out = outFactory.getOutForClass(RetryableOperationTest::class)
          val fakeTimeProvider = FakeTimeProvider()
          var executionCount = 0

          val retryableOperation =
            RetryableOperation<String>(
              operation = { input ->
                executionCount++
                throw TestException()
              },
              out = out,
              operationName = "always-failing-operation",
              inputValType = ValType.STRING_USER_AGNOSTIC,
              retryDelayMs = 150,
              timeProvider = fakeTimeProvider,
            )

          // Execute in async context so we can control time advancement
          val job =
            async {
              shouldThrow<TestException> {
                retryableOperation.execute("test-input")
              }
            }

          // Advance time to complete the delay
          fakeTimeProvider.advanceTime(150)

          withTimeout(1.seconds) {
            job.await()
          }

          executionCount shouldBe 2

          // Verify debug log was written
          val logLines = testOutManager.accumulatedLines()
          logLines.size shouldBe 1
          logLines[0].message shouldBe "[always-failing-operation] failed, retrying once"
        }
      }

      describe("GIVEN an operation with custom parameters") {
        it("WHEN executed THEN should use custom operation name and input type") {
          val outFactory = outFactory
          val out = outFactory.getOutForClass(RetryableOperationTest::class)
          val fakeTimeProvider = FakeTimeProvider()
          var executionCount = 0

          val retryableOperation =
            RetryableOperation<Int>(
              operation = { input ->
                executionCount++
                if (executionCount == 1) {
                  throw TestException()
                }
              },
              out = out,
              operationName = "custom-operation",
              inputValType = ValType.NUMBER_OF_NOTES,
              retryDelayMs = 50,
              timeProvider = fakeTimeProvider,
            )

          // Execute in async context so we can control time advancement
          val job =
            async {
              retryableOperation.execute(42)
            }

          // Advance time to complete the delay
          fakeTimeProvider.advanceTime(50)

          withTimeout(1.seconds) {
            job.await()
          }

          executionCount shouldBe 2

          // Verify debug log contains custom operation name
          val logLines = testOutManager.accumulatedLines()
          logLines.size shouldBe 1
          logLines[0].message shouldBe "[custom-operation] failed, retrying once"

          // Verify logged values contain the input with correct type and delay
          val values = logLines[0].values
          values.size shouldBe 3
          values[0].value shouldBe 42
          values[0].valType shouldBe ValType.NUMBER_OF_NOTES
          values[1].value.shouldBeInstanceOf<TestException>()
          values[2].value shouldBe 50L
          values[2].valType shouldBe ValType.MILLIS_DELAY
          values[2].description shouldBe "delay_before_retry"
        }
      }

      describe("GIVEN retry timing verification") {
        it("WHEN operation fails THEN should respect the retry delay") {
          val outFactory = outFactory
          val out = outFactory.getOutForClass(RetryableOperationTest::class)
          val fakeTimeProvider = FakeTimeProvider()
          val customDelayMs = 500L
          var firstExecutionTime = 0L
          var secondExecutionTime = 0L
          var executionCount = 0

          val retryableOperation =
            RetryableOperation<String>(
              operation = { input ->
                executionCount++
                if (executionCount == 1) {
                  firstExecutionTime = fakeTimeProvider.currentMillis()
                  throw TestException()
                } else {
                  secondExecutionTime = fakeTimeProvider.currentMillis()
                }
              },
              out = out,
              operationName = "timing-test",
              retryDelayMs = customDelayMs,
              timeProvider = fakeTimeProvider,
            )

          // Execute in async context so we can control time advancement
          val job =
            async {
              retryableOperation.execute("test-input")
            }

          // Advance time to complete the delay
          fakeTimeProvider.advanceTime(customDelayMs)

          withTimeout(1.seconds) {
            job.await()
          }

          executionCount shouldBe 2

          // Verify the timing - second execution should be exactly delay after first
          (secondExecutionTime - firstExecutionTime) shouldBe customDelayMs
        }
      }
    }
  })
