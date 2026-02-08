package com.thorg.test.integsetup.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.surface.AsgardInTestsMaxAttemptsForWaitingReachedException
import com.asgard.core.exception.surface.AsgardLateSuccessSLAMissException
import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.sla.data.SLAConfigImpl
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.testsetup.describe_spec.AwaitingEventListener
import io.kotest.common.ExperimentalKotest
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// An enum to control our fake listener outcomes.
enum class Outcome { SUCCESS, TIMEOUT }

data class FakeSlaConfig(
  override val attemptsForPostTimeoutDeemedAsFailureIfMoreThan1: Int,
  override val howLongToWaitPerAttempt: Duration,
) : SLAConfigImpl(
    howManyNotes = 1,
    howLongToWaitPerAttempt = howLongToWaitPerAttempt,
  )

// Our test spec that extends ThorgKernelDescribeSpec so we get a real ThorgKernelForTests.
@OptIn(ExperimentalKotest::class)
class ThorgKernelForTestsImplIntegTest :
  ThorgKernelDescribeSpec({
    describe("ThorgKernelForTestsImplIntegTest") {

      describe("executeAndWaitForAwaitingListener").config(isIntegTestEnabled()) {

        it("executes successfully when listener returns success immediately") {
          // Arrange: the listener returns SUCCESS on the first (and only) attempt.
          val listener = FakeAwaitingEventListener(mutableListOf(Outcome.SUCCESS))
          val expectedResult = "expected result"
          var assertionExecuted = false

          // Act: call the function.
          kernel.executeAndWaitForAwaitingListener(
            funcToExecute = { expectedResult },
            awaitingEventListener = listener,
            assertionBlock = { input ->
              assertEquals(expectedResult, input)
              assertionExecuted = true
            },
            slaConfig = FakeSlaConfig(3, 1.seconds),
          )

          // Assert: the assertion block was executed and the listener was called once.
          assertEquals(1, listener.callCount)
          assertEquals(true, assertionExecuted)
        }

        it("throws AsgardLateSuccessSLAMissException when listener times out then succeeds") {
          // Arrange: first attempt TIMEOUT then SUCCESS.
          val listener = FakeAwaitingEventListener(mutableListOf(Outcome.TIMEOUT, Outcome.SUCCESS))
          val expectedResult = "late success result"

          // Act & Assert: the function should throw an AsgardLateSuccessSLAMissException.
          val exception =
            assertFailsWith<AsgardLateSuccessSLAMissException> {
              kernel.executeAndWaitForAwaitingListener(
                funcToExecute = { expectedResult },
                awaitingEventListener = listener,
                assertionBlock = { input ->
                  // Even though the assertion passes...
                  assertEquals(expectedResult, input)
                },
                slaConfig = FakeSlaConfig(2, 1.seconds),
              )
            }
          // Optionally, check that the exception message contains the expected text.
          assert(exception.message?.contains("Failed to meet SLA") == true)
          assertEquals(2, listener.callCount)
        }

        it("throws AsgardInTestsMaxAttemptsForWaitingReachedException when all attempts time out") {
          // Arrange: all attempts result in TIMEOUT.
          val attempts = 3
          val outcomes = MutableList(attempts) { Outcome.TIMEOUT }
          val listener = FakeAwaitingEventListener(outcomes)
          val expectedResult = "result"

          // Act & Assert: expect an
          // AsgardInTestsMaxAttemptsForWaitingReachedException from the final attempt.
          assertFailsWith<AsgardInTestsMaxAttemptsForWaitingReachedException> {
            kernel.executeAndWaitForAwaitingListener(
              funcToExecute = { expectedResult },
              awaitingEventListener = listener,
              assertionBlock = { _ ->
                error("Assertion block should not be executed when all attempts timeout")
              },
              slaConfig = FakeSlaConfig(attempts, 1.seconds),
            )
          }
          assertEquals(attempts, listener.callCount)
        }

        it("propagates assertion failure if the assertion block fails") {
          // Arrange: listener returns SUCCESS immediately.
          val listener = FakeAwaitingEventListener(mutableListOf(Outcome.SUCCESS))
          val expectedResult = "result"

          // Act & Assert: the error from the assertion block should be propagated.
          val exception =
            assertFailsWith<IllegalStateException> {
              kernel.executeAndWaitForAwaitingListener(
                funcToExecute = { expectedResult },
                awaitingEventListener = listener,
                assertionBlock = { _ ->
                  throw IllegalStateException("Assertion failed")
                },
                slaConfig = FakeSlaConfig(1, 1.seconds),
              )
            }
          assertEquals(1, listener.callCount)
        }
      }
    }
  })

// A fake AwaitingEventListener that will simulate success or timeout based on a list of outcomes.
class FakeAwaitingEventListener(
  private val outcomes: MutableList<Outcome>,
) : AwaitingEventListener {
  var callCount = 0

  // This overload is not used in our tests.
  override suspend fun _protectedAwait() {
    callCount++
    when (outcomes.removeAt(0)) {
      Outcome.SUCCESS -> return

      Outcome.TIMEOUT -> throw AsgardTimeoutException(
        MessageWithValues(
          "Simulated timeout at call $callCount",
        ),
      )
    }
  }

  override val sourceComponentName: String
    get() = "FakeAwaitingEventListener"

  override val eventTypes: Set<com.thorg.core.orchestration.events.EventType>
    get() = emptySet()

  override val eventHandler: suspend (rawEvent: com.thorg.core.orchestration.events.data.Event) -> Unit
    get() = { /* no-op */ }

  override fun toString(): String = "FakeAwaitingEventListener"

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false
}
