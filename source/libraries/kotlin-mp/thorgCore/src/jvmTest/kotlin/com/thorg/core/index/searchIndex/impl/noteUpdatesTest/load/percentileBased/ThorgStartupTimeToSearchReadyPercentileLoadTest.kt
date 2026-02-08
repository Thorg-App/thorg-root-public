package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.load.percentileBased

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.doesNotContainKey
import com.asgard.core.lifecycle.use
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.asgard.core.threading.atomic.AsgardAtomicLong
import com.asgard.core.util.time.Stopwatch
import com.asgard.core.util.time.currentMillis
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.asgard.testTools.extensionMethods.sample
import com.asgard.testTools.isPercentileLoadTestEnabled
import com.asgard.testTools.platform.RuntimeInfo
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.sla.data.PercentileSLAConfig
import com.thorg.sla.impl.PercentileRunValidator
import com.thorg.sla.impl.ThorgSLA
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.data.CopiedAndDestWorkspace
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import com.thorg.testsetup.kernelForTest.assertSearchable
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class SlaAndPreppedWorkspace(
  val sla: PercentileSLAConfig,
  val prepped: CopiedAndDestWorkspace,
)

/** [StartupTimeToSearchReadyPercentileLoadTest](thorg://notes/fooi29vovwfjq3vocgkce5s) */
@OptIn(ExperimentalKotest::class)
@AnchorPoint("anchor_point.fooi29vovwfjq3vocgkce5s")
class ThorgStartupTimeToSearchReadyPercentileLoadTest :
  AsgardDescribeSpec(
    {
      val describeSpec = this
      val simpleName = ThorgStartupTimeToSearchReadyPercentileLoadTest::class.simpleName!!
      val out = describeSpec.outFactory.getOutForClass(ThorgStartupTimeToSearchReadyPercentileLoadTest::class)

      describe(simpleName).config(enabledIf = { isPercentileLoadTestEnabled() }) {

        out.infoHighlight(RuntimeInfo.current().toJson())

        ThorgSLA.StartupSLA.untilSearchIsReadyPercentileSLA
          .filter { !it.shouldExclude }
          .map { sla ->
            SlaAndPreppedWorkspace(
              sla = sla,
              prepped = prepareWorkspaceDirWithNotes(out, sla.howManyNotes),
            )
          }.forEach { slaAndWorkspace ->
            val sla = slaAndWorkspace.sla
            val prepped = slaAndWorkspace.prepped

            val percentileRunValidator =
              PercentileRunValidator(
                sla.howManyNotes,
                sla.expectedPercentiles,
                outFactory,
              )

            val testName = "Percentile SLA [$sla] - $simpleName"

            it(testName) {
              for (i in 1..sla.howManyRuns) {
                val elapsed = measureStartupTimeTillSearchIsReady(out, prepped)

                percentileRunValidator.record(elapsed)
              }

              percentileRunValidator.validateSLAIsMet()
              out.infoHighlight("Percentile SLA for startup [$sla] is met.")
            }
          }
      }
    },
    config = AsgardDescribeSpecConfig.FOR_LOAD_TEST,
  )

private suspend fun closeKernelForWorkspace(
  kernelInstance: ThorgKernelForTests?,
  out: Out,
  workspaceDir: DirectoryWorkspace,
) {
  if (kernelInstance != null) {
    try {
      out.info("Closing kernel for workspace: ${workspaceDir.path}")
      kernelInstance.close()
    } catch (closeError: Throwable) {
      out.error(
        "Error closing kernel for workspace ${workspaceDir.path}: ${closeError.message}",
        Val(closeError, ValType.THROWABLE_KT),
      )
    }
  } else {
    out.warn("Kernel instance was null, couldn't close for workspace: ${workspaceDir.path}")
  }
}

private suspend fun prepareWorkspaceDirWithNotes(
  out: Out,
  howManyNotes: Int,
): CopiedAndDestWorkspace {
  val workspace =
    com.thorg.test.integsetup.TestWorkspaceCreator.instance().createNewWorkspaceWith1VaultPopulated(
      "startup_test_${howManyNotes}_notes_",
      howManyNotes,
    )

  ThorgKernelTestSetup
    .startKernelWaitFor(
      workspaceDir = workspace.workspace,
      desiredStatesToMeet = listOf(WorkspaceStateMarker.SearchIsReady),
      thorgTestContext =
        ThorgTestContext(
          configOverrides =
            ConfigOverrides(
              visitationHistoryConfig =
                VisitationHistoryConfigImpl
                  .defaultForTests()
                  .withMinVisitHistoryThreshold(0.milliseconds)
                  .withMaxInSequenceBuffer(30000),
            ),
        ),
    ).use { kernel ->
      writeDummyVisitEventsInIncreasingTimestampOrderForAllNotes(kernel)
    }

  return workspace
}

private val howManyFocusUnfocusPairs = 1

private suspend fun writeDummyVisitEventsInIncreasingTimestampOrderForAllNotes(kernelInstance: ThorgKernelForTests) {
  val howManyEventsCounter = AsgardAtomicLong(0)
  val visitHistoryService = kernelInstance.visitHistoryService

  kernelInstance.workspace().notes().forEach { note ->
    for (i in 1..howManyFocusUnfocusPairs) {
      visitHistoryService.enqueueUnresolvedEvent(
        UnresolvedPendingVisitEvent(
          path = note.filePath,
          action = VisitAction.FOCUS,
          timestampMillisSinceEpoch = currentMillis(),
        ),
      )
      howManyEventsCounter.incrementAndGet()

      visitHistoryService.enqueueUnresolvedEvent(
        UnresolvedPendingVisitEvent(
          path = note.filePath,
          action = VisitAction.UNFOCUS,
          timestampMillisSinceEpoch = currentMillis(),
        ),
      )
      howManyEventsCounter.incrementAndGet()
    }
  }

  visitHistoryService.awaitUnfocusWriteCompletion(10.seconds)
  println("Wrote ${howManyEventsCounter.get()} visit events for ${kernelInstance.notes().size} notes.")

  kernelInstance.awaitZeroOutstandingEventsWithoutDelay(31.seconds)

  val visitEventsForUser =
    visitHistoryService.getAllVisitEventsForUser(kernelInstance.workspace().getVaults())

  visitEventsForUser.allFlat() shouldHaveAtLeastSize (howManyFocusUnfocusPairs * kernelInstance.notes().size)
}

private val mapValidatedThatVisitEventsPresent = mutableMapOf<DirectoryWorkspace, Boolean>()

private suspend fun AsgardDescribeSpec.measureStartupTimeTillSearchIsReady(
  out: Out,
  prepped: CopiedAndDestWorkspace,
): Duration {
  val copied = prepped.copied
  val workspaceDir = prepped.workspace

  var kernelInstance: ThorgKernelForTests? = null
  val stopwatch = Stopwatch().start()
  try {
    out.infoHighlight("Starting ThorgKernel for workspace: ${workspaceDir.path}")

    // ThorgKernelTestSetup performs the wait internally
    kernelInstance =
      ThorgKernelTestSetup.startKernelWaitFor(
        workspaceDir = workspaceDir,
        desiredStatesToMeet = listOf(WorkspaceStateMarker.SearchIsReady),
        thorgTestContext = ThorgTestContext.empty(),
      )

    stopwatch.stop()

    // Sanity check that we can search some notes.
    copied.searchTestNotes
      .sample(2)
      .assertSearchable(kernelInstance)

    if (mapValidatedThatVisitEventsPresent.doesNotContainKey(workspaceDir)) {
      // sanity check visit event existence
      kernelInstance.visitHistoryService
        .getAllVisitEventsForUser(kernelInstance.workspace().getVaults())
        .allFlat()
        .shouldHaveAtLeastSize(kernelInstance.notes().size * 1 * howManyFocusUnfocusPairs)

      mapValidatedThatVisitEventsPresent[workspaceDir] = true
    }

    out.info("ThorgKernel reached desired states: search is ready in ${stopwatch.elapsed()}")
    return stopwatch.elapsed()
  } catch (exc: Throwable) {
    if (stopwatch.isRunning) stopwatch.stop()

    throw RuntimeException(
      "Error during kernel startup after [${stopwatch.elapsed()}] or measurement for workspace ${workspaceDir.path}, see cause.",
      exc,
    )
  } finally {
    // Ensure kernel resources are released, even if SLA failed or startup errored.
    closeKernelForWorkspace(kernelInstance, out, workspaceDir)

    // Clear accumulated lines if there were no issues or throw if there were.
    if (testOutManager.anyLinesAtOrAbove(LogLevel.DATA_ERROR)) {
      throw AssertionError(
        "No failures. BUT issue in log found. " +
          testOutManager.createMessageForOffendingLinesBreachDumpsLogs(
            LogLevel.DATA_ERROR,
          ),
      )
    } else {
      testOutManager.clearAccumulatedLines()
    }
  }
}
