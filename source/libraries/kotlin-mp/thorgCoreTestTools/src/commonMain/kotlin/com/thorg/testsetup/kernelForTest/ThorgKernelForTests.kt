package com.thorg.testsetup.kernelForTest

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.exception.surface.AsgardLateSuccessSLAMissException
import com.asgard.core.exception.surface.AsgardTimeoutException
import com.asgard.core.out.impl.for_tests.testout.TestOutManager
import com.asgard.core.util.time.FakeTimeProvider
import com.thorg.core.data.core.Vault
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.sla.data.SLAConfig
import com.thorg.testsetup.asserter.RawIndexAsserter
import com.thorg.testsetup.asserter.ThorgKernelAsserter
import com.thorg.testsetup.data.Copied
import com.thorg.testsetup.data.PreCopied
import com.thorg.testsetup.data.SearchTestNote
import com.thorg.testsetup.describe_spec.AwaitingEventListener
import com.thorg.testsetup.kernelForTest.testNote.TestNoteFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * [ThorgThorgKernelForTests](thorg://notes/m96lr409micdcccdj7oua1i)
 *
 * This is an extension interface of ThorgKernel with additional methods
 * that are going to be useful for state validation. */
@AnchorPoint("anchor_point.3N2R3TLlQYW0Y5rs9w3jZz3q")
interface ThorgKernelForTests : ThorgKernel {
  val testOutManager: TestOutManager
  val asserter: ThorgKernelAsserter
  val rawIndexAsserter: RawIndexAsserter

  val testNoteFactory: TestNoteFactory

  /**
   * Notes that the test kernel was initialized with.
   *
   * Not all the test kernels will have this, also if kernel modifies
   * notes this will get stale.  */
  val copiedBeforeInit: Copied?
  val preCopiedBeforeInit: PreCopied?
  val fileChangesEventEmitter: ManualFileChangesEventEmitter

  @Deprecated("use await methods")
  suspend fun waitForNoOutstandingEvents()

  /**
   * This method will:
   *
   * At high level:
   * 1. Register the given [[awaitingEventListener]] to listen for events.
   * 2. Execute the [[funcToExecute]].
   * 3. Wait for [[awaitingEventListener]] [[AwaitingEventListener._protectedAwait]] to complete.
   * 4. Perform assertions on the output of [[funcToExecute]].
   *
   * #### [[AsgardLateSuccessSLAMissException]] special logic:
   * IF we encounter a [[AsgardTimeoutException]] during waiting for [[awaitingEventListener]]:
   * - THEN: we will attempt to wait for couple more times (up to [[SLAConfig.attemptsForPostTimeoutDeemedAsFailureIfMoreThan1]]).
   *    - IF [we got the desired state from awaiter]: THEN [perform assertions]
   *        - IF [[assertions pass]]: THEN: throw successful but missed sla exceptions this will
   *                                        allow higher level to know that we missed SLA but
   *                                        were successful.
   *        - IF [[assertions fail]]: THEN: throw the assertion error.
   *    - IF [[we did not get the desired state from awaiter]]: THEN: throw the timeout exception.
   *
   * @throws AsgardLateSuccessSLAMissException if the assertions pass but timeout has been breached.
   * */
  suspend fun <TAssertionInput> executeAndWaitForAwaitingListener(
    funcToExecute: suspend () -> TAssertionInput,
    awaitingEventListener: AwaitingEventListener,
    assertionBlock: suspend (TAssertionInput) -> Unit,
    slaConfig: SLAConfig,
  )

  /**
   * Executes the [[funcToExecute]] and waits for Thorg to settle reaching 0 outstanding
   * events (using [ThorgKernelSettledAwaiter]) prior to running the [[assertionBlock]].
   *
   * IF SLA is missed will wait per SLA configuration (but still throw) refer to [[executeAndWaitForAwaitingListener]] for explanation on waiting further and throwing, in
   * cases of missed SLA.
   * */
  suspend fun <TAssertionInput> executeAndWaitForThorgToSettlePriorToAssert(
    funcToExecute: suspend () -> TAssertionInput,
    assertionBlock: suspend (TAssertionInput) -> Unit,
    slaConfig: SLAConfig,
  )

  /**
   * Await zero outstanding events accounting for min delay.
   *
   * Will use [ThorgKernelSettledAwaiter] */
  suspend fun awaitZeroOutstandingEventsWithMinDelay(timeout: Duration = 30_002.milliseconds)

  suspend fun awaitZeroOutstandingEventsWithoutDelay(timeout: Duration = 30_003.milliseconds)

  /**
   * Gets the FakeTimeProvider if one is configured, otherwise throws an exception.
   * Use this in tests that need to control time.
   */
  fun getFakeTimeProvider(): FakeTimeProvider
}

suspend fun Collection<SearchTestNote>.assertSearchable(kernelInstance: ThorgKernelForTests) {
  this.forEach { kernelInstance.asserter.assertSearchable(it) }
}

suspend fun ThorgKernelForTests.firstVault(): Vault = this.workspace().getVaults().first()
