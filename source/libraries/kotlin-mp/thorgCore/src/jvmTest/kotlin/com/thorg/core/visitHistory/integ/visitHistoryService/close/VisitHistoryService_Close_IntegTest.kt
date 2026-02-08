package com.thorg.core.visitHistory.integ.visitHistoryService.close

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.util.uuidFactory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private lateinit var kernel: ThorgKernelForTests
private var focusTimestamp: Long = 0

class VisitHistoryService_Close_IntegTest :
  AsgardDescribeSpec({

    describe(VisitHistoryService_Close_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

      /** [AutoUnfocus: On Shutdown - Test case](thorg://notes/rcu9rfm0ibtsdeh8sh03uq5) */
      @AnchorPoint("anchor_point.hOXbHV6OnxA1VvEA3WakoOy5")
      describe("WHEN we close the kernel without UNFOCUS event from note") {

        kernel =
          ThorgKernelTestSetup.createBrandNewWorkspaceStartKernel(
            listOf(WorkspaceStateMarker.SearchIsReady),
            uuidFactory().randomUUID(),
            thorgTestContext =
              ThorgTestContext(
                configOverrides =
                  ConfigOverrides(
                    visitationHistoryConfig =
                      VisitationHistoryConfigImpl
                        .defaultForTests()
                        .withMinVisitHistoryThreshold(0.milliseconds),
                  ),
              ),
          )

        val directoryWorkspace = kernel.workspace().directoryWorkspace

        val note1 = kernel.testNoteFactory.createTestNote("note-1").note
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        val recordedMillisProvider = RecordingCurrentMillisProvider()

        // Record a visit
        focusTimestamp = recordedMillisProvider.getCurrentMillisAndRecord()
        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note1.filePath,
            action = VisitAction.FOCUS,
            timestampMillisSinceEpoch = focusTimestamp,
          ),
        )
        delay(200)

        // close the kernel, this is expected to trigger CLOSE visit event.
        kernel.close()

        it("Restart the kernel") {
          // Restart the kernel
          kernel =
            ThorgKernelTestSetup.startKernelWaitFor(
              directoryWorkspace,
              listOf(WorkspaceStateMarker.SearchIsReady),
              thorgTestContext = ThorgTestContext.empty(),
            )
        }

        val bundle =
          kernel.visitHistoryService.getAllVisitEventsForUser(
            kernel.workspace().getVaults(),
          )

        it("THEN we should record 1 pair (FOCUS + auto-UNFOCUS on close)") {
          bundle.pairsForNote[note1.id]!!.shouldHaveSize(1)
        }

        it("THEN the pair should have the correct focus timestamp") {
          bundle.pairsForNote[note1.id]!!.first().focusTimestampMillis shouldBe focusTimestamp
        }

        it("THEN the unfocus should have been timestamped in last minute") {
          val unfocusTimestamp = bundle.pairsForNote[note1.id]!!.first().unfocusTimestampMillis

          val currentTime = System.currentTimeMillis()

          ((currentTime - unfocusTimestamp) < 60_000L) shouldBe true
        }

        describe("WHEN we close the kernel again AND restart it") {
          kernel.close()

          kernel =
            ThorgKernelTestSetup.startKernelWaitFor(
              directoryWorkspace,
              listOf(WorkspaceStateMarker.SearchIsReady),
              thorgTestContext = ThorgTestContext.empty(),
            )

          it("THEN we should still have 1 pair for the note") {
            val bundleAfterRestart =
              kernel.visitHistoryService.getAllVisitEventsForUser(
                kernel.workspace().getVaults(),
              )

            bundleAfterRestart.pairsForNote[note1.id]!!.shouldHaveSize(1)
          }
        }
      }
    }

    afterSpec {
      if (::kernel.isInitialized) {
        kernel.close()
      }
    }
  })
