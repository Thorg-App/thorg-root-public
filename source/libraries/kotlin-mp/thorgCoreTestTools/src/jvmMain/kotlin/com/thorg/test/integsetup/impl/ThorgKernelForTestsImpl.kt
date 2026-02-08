package com.thorg.test.integsetup.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardInTestsMaxAttemptsForWaitingReachedException
import com.asgard.core.exception.surface.AsgardLateSuccessSLAMissException
import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.util.time.FakeTimeProvider
import com.asgard.core.util.time.RealTimeProvider
import com.asgard.core.util.time.TimeProvider
import com.thorg.core.Constants
import com.thorg.core.data.InternalObjects
import com.thorg.core.data.Workspace
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.kernel.internalApi.KernelInternalAPI
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.impl.ThorgKernelImpl
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.testutil.ThorgKernelSettledAwaiter
import com.thorg.sla.data.SLAConfig
import com.thorg.test.integsetup.kernelForTest.testNote.TestNoteFactoryImpl
import com.thorg.testsetup.asserter.RawIndexAsserter
import com.thorg.testsetup.asserter.RawIndexAsserterImpl
import com.thorg.testsetup.asserter.ThorgKernelAsserter
import com.thorg.testsetup.data.Copied
import com.thorg.testsetup.data.PreCopied
import com.thorg.testsetup.describe_spec.AwaitingEventListener
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import com.thorg.testsetup.kernelForTest.testNote.TestNoteFactory
import kotlin.system.measureTimeMillis
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class WaiterWithRetry(
  outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(WaiterWithRetry::class)

  data class Result(
    var didFailSLA: Boolean = false,
    var lastTimeoutException: AsgardTimeoutException? = null,
  )

  suspend fun waitWithRetry(
    awaitable: Awaitable,
    slaConfig: SLAConfig,
  ): Result {
    val waitResult = Result()

    // Try up to max attempts record fail SLA if fails
    for (attempt in 1..slaConfig.attemptsForPostTimeoutDeemedAsFailureIfMoreThan1) {
      try {
        val millis =
          measureTimeMillis {
            awaitable.await(timeout = slaConfig.howLongToWaitPerAttempt)
          }

        out.infoHighlight(
          "waiting_for_event_listener_to_completed: $awaitable",
          Val(millis, ValType.METRIC_MILLIS, "wait_time"),
        )

        // We were able to get through waiting for the event listener.
        break
      } catch (exc: AsgardTimeoutException) {
        // We ony want to catch the timeout exception and allow other exceptions
        // to fail the test right away.
        waitResult.didFailSLA = true
        waitResult.lastTimeoutException = exc

        if (attempt == slaConfig.attemptsForPostTimeoutDeemedAsFailureIfMoreThan1) {
          // If we are at the last attempt we should not even go assertions. We should
          // fail right away be rethrowing.
          throw AsgardInTestsMaxAttemptsForWaitingReachedException(
            attemptsUsed = attempt,
            lastTimeoutException = exc,
            additionalInfo = "We were waiting for [$awaitable]",
          )
        }
      }
    }
    return waitResult
  }
}

data class ThorgKernelForTestsConfig(
  val delayDurationPriorToSettleCheck: Duration =
    Constants.TestConstants.Delay.FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT,
  /**
   * Time provider to use for time-related operations.
   * Use FakeTimeProvider for predictable, controllable time in tests.
   */
  val timeProvider: TimeProvider = RealTimeProvider(),
)

class ThorgKernelForTestsImpl(
  override val outFactory: OutFactory,
  private val kernel: ThorgKernel,
  private val thorgKernelForTestConfig: ThorgKernelForTestsConfig = ThorgKernelForTestsConfig(),
  override val copiedBeforeInit: Copied? = null,
  override val preCopiedBeforeInit: PreCopied? = null,
) : ThorgKernelForTests {
  private val out = outFactory.getOutForClass(ThorgKernelForTestsImpl::class)

  override val asserter = ThorgKernelAsserter(kernel)
  override val rawIndexAsserter: RawIndexAsserter
    get() =
      RawIndexAsserterImpl(
        kernel.internalObjects().dir.luceneIndex,
        outFactory,
      )

  override val testNoteFactory: TestNoteFactory = TestNoteFactoryImpl(kernel)
  override val fileChangesEventEmitter: ManualFileChangesEventEmitter
    get() = this.internalObjects().manualFileChangesEventEmitter

  override val testOutManager: TestOutManager
    get() = TestOutManager.standard()

  override val api: KernelInternalAPI
    get() = kernel.api

  override suspend fun waitForInitializationToComplete() = kernel.waitForInitializationToComplete()

  override suspend fun getOrIndexNote(filePath: String) = kernel.getOrIndexNote(filePath)

  @Deprecated(
    "Use await methods instead",
    replaceWith = ReplaceWith("awaitZeroOutstandingEvents"),
  )
  override suspend fun waitForNoOutstandingEvents() {
    this.awaitZeroOutstandingEventsNoMinDelay(30.seconds)
  }

  private fun eventSystem() = (kernel as ThorgKernelImpl).eventSystem

  override suspend fun <TAssertionInput> executeAndWaitForThorgToSettlePriorToAssert(
    funcToExecute: suspend () -> TAssertionInput,
    assertionBlock: suspend (TAssertionInput) -> Unit,
    slaConfig: SLAConfig,
  ) {
    // Execute the function, that we want to perform.
    val assertionInput = funcToExecute()

    // Wait for the awaitable to allow thorg kernel to reach 0 outstanding events.
    val awaitable = thorgKernelAwaiterWithMinDelay()

    out.infoHighlight("Waiting for kernel to settle: $awaitable")
    val waiter = WaiterWithRetry(outFactory)
    val waitResult =
      waiter.waitWithRetry(
        awaitable,
        slaConfig,
      )

    // Perform the assertion post the event listener has completed.
    assertionBlock(assertionInput)

    if (waitResult.didFailSLA) {
      // Throw special exception that can signal test it can be retried.
      throw asgardLateSuccessSLAMissException(
        waitResult.lastTimeoutException,
        awaitable,
      )
    }
  }

  override suspend fun awaitZeroOutstandingEventsWithMinDelay(timeout: Duration) {
    thorgKernelAwaiterWithMinDelay().await(timeout)
  }

  override suspend fun awaitZeroOutstandingEventsWithoutDelay(timeout: Duration) {
    ThorgKernelSettledAwaiter
      .standard(
        this,
        delayDurationPriorToSettleCheck = Duration.ZERO,
      ).await(timeout)
  }

  /**
   * This awaiter already accounts for minimum delay prior to awaiting. Hence,
   * we do NOT need to add additional delays. */
  private fun thorgKernelAwaiterWithMinDelay() =
    ThorgKernelSettledAwaiter.standard(
      this,
      delayDurationPriorToSettleCheck = thorgKernelForTestConfig.delayDurationPriorToSettleCheck,
    )

  override suspend fun <TAssertionInput> executeAndWaitForAwaitingListener(
    funcToExecute: suspend () -> TAssertionInput,
    awaitingEventListener: AwaitingEventListener,
    assertionBlock: suspend (TAssertionInput) -> Unit,
    slaConfig: SLAConfig,
  ) {
    val waiter = WaiterWithRetry(outFactory)

    try {
      eventSystem().registerToListenForEvent(awaitingEventListener)

      // Execute the function, that we want to perform.
      val assertionInput = funcToExecute()

      // Wait for the awaitable event listener to reach its completion state.
      out.infoHighlight("Waiting for event listener to complete: $awaitingEventListener")
      val waitResult = waiter.waitWithRetry(awaitingEventListener, slaConfig)

      // Perform the assertion post the event listener has completed.
      assertionBlock(assertionInput)

      if (waitResult.didFailSLA) {
        // Throw special exception that can signal test it can be retried.
        throw asgardLateSuccessSLAMissException(
          waitResult.lastTimeoutException,
          awaitingEventListener,
        )
      }
    } finally {
      eventSystem().unregisterEventListener(awaitingEventListener)
    }
  }

  private fun asgardLateSuccessSLAMissException(
    lastTimeoutException: AsgardTimeoutException?,
    awaitable: Awaitable,
  ) = AsgardLateSuccessSLAMissException(
    MessageWithValues(
      "Failed to meet SLA",
      Val(
        lastTimeoutException!!,
        ValType.THROWABLE_KT,
        "last_timeout_exception_message",
      ),
      Val(
        awaitable,
        ValType.AWAITABLE,
      ),
    ),
  )

  override fun workspace(): Workspace = kernel.workspace()

  override fun configManager(): ThorgConfigManager = kernel.configManager()

  override suspend fun doesWorkspaceStateEncompass(workspaceStateMarker: com.thorg.core.data.workspaceState.WorkspaceStateMarker): Boolean =
    kernel.doesWorkspaceStateEncompass(workspaceStateMarker)

  override suspend fun registerEventListener(eventListener: EventListener) {
    kernel.registerEventListener(eventListener)
  }

  override suspend fun unregisterEventListener(eventListener: EventListener) {
    kernel.unregisterEventListener(eventListener)
  }

  override suspend fun emitEvent(event: Event) {
    kernel.emitEvent(event)
  }

  override suspend fun awaitZeroOutstandingEventsNoMinDelay(timeout: Duration) {
    kernel.awaitZeroOutstandingEventsNoMinDelay(timeout)
  }

  override fun internalObjects(): InternalObjects = kernel.internalObjects()

  override val noteMutator: NoteMutator
    get() = kernel.noteMutator

  override val visitHistoryService
    get() = kernel.visitHistoryService

  override val deepHealthChecker: com.thorg.core.health.DeepHealthChecker
    get() = kernel.deepHealthChecker

  override val homeThorgDirectory: HomeThorgDirectory
    get() = kernel.homeThorgDirectory

  override val initializationTracker
    get() = kernel.initializationTracker

  override suspend fun close() {
    kernel.close()
  }

  override suspend fun dumpDebugStateAsJson(): String = kernel.dumpDebugStateAsJson()

  override fun getFakeTimeProvider(): FakeTimeProvider {
    val timeProvider = thorgKernelForTestConfig.timeProvider
    if (timeProvider is FakeTimeProvider) {
      return timeProvider
    } else {
      throw IllegalStateException(
        "Expected FakeTimeProvider but got ${timeProvider::class.simpleName}. " +
          "Make sure to configure ThorgKernelForTestsConfig with a FakeTimeProvider.",
      )
    }
  }
}
