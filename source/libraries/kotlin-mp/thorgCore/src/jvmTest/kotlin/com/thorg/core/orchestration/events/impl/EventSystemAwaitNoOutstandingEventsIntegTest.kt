package com.thorg.core.orchestration.events.impl

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.Constants
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPoint.BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.chaos.BlockAllowsReReleaseSnail
import com.thorg.testsetup.data.id
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

private val chaosSnail = BlockAllowsReReleaseSnail()

@OptIn(ExperimentalKotest::class)
class EventSystemAwaitNoOutstandingEventsIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(EventSystemAwaitNoOutstandingEventsIntegTest::class.simpleName!!)
        .config(isIntegTestEnabled()) {

          describe("GIVEN created new note") {
            val note =
              kernel.getByIdOrThrow(
                kernel.copiedBeforeInit!!
                  .searchTestNotes
                  .first()
                  .id(),
              )

            describe("WHEN we block background processing, and we delete the note") {
              it("Sanity check that there are no outstanding events to start") {
                kernel.awaitZeroOutstandingEventsWithoutDelay()

                kernel
                  .internalObjects()
                  .fileChangeOutstandingEventsCounter
                  .getOutstandingEventsCount()
                  .shouldBe(0)
              }

              chaosSnail.block(BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun)

              kernel.noteMutator.deleteNote(note)

              it("THEN there is one outstanding file event") {
                kernel
                  .internalObjects()
                  .fileChangeOutstandingEventsCounter
                  .getOutstandingEventsCount()
                  .shouldBe(1)
              }

              it("THEN waiting for kernel to stabilize for a second should timeout") {
                val withTimeoutOrNull =
                  withTimeoutOrNull(Constants.TestConstants.Delay.FOR_EVENT_SYSTEM_TO_RECEIVE_FILE_CHANGE_EVENT + 100.milliseconds) {
                    kernel.awaitZeroOutstandingEventsWithoutDelay()
                    "did not timeout"
                  }

                withTimeoutOrNull shouldBe null
              }
              chaosSnail.releaseAllInteractionPoints()
            }
          }
        }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(
        10,
        listOf(
          WorkspaceStateMarker.DirectoriesAreBeingMonitored,
          WorkspaceStateMarker.SearchIsReady,
        ),
        chaosSnail = chaosSnail,
        waitForInitialization = false,
      ),
  )
