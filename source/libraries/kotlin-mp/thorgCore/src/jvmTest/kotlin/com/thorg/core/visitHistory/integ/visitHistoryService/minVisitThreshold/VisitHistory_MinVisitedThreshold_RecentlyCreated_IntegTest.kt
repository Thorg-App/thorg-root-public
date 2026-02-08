package com.thorg.core.visitHistory.integ.visitHistoryService.minVisitThreshold

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.core.util.time.currentMillis
import com.asgard.testTools.awaitility.AsgardAwaitility
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitAction.FOCUS
import com.thorg.core.visitHistory.impl.RecentlyCreatedNoteTrackerImpl
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.extensions.getPairsForNoteForCurrentUser
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.test.integsetup.kernelForTest.getByIdOrNull
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Tests for [Override of Minimum visitation threshold on note creation](thorg://notes/2gw4dznqxnq0e48r230topw).
 *
 * When a note is recently created (within 5 seconds), the minimum visitation threshold
 * should be overridden to 0, allowing the visit to be recorded immediately.
 *
 * This replaces the previous "in close vicinity to create" logic that used the
 * now-removed `createdMillis` field. Instead, we use [RecentlyCreatedNoteTracker]
 * to track notes that were recently created.
 */
@Suppress("ClassName")
@AnchorPoint("anchor_point.lyEiwGUZuDycOXh1mIyaizrs.E")
@OptIn(ExperimentalKotest::class)
class VisitHistory_MinVisitedThreshold_RecentlyCreated_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_MinVisitedThreshold_RecentlyCreated_IntegTest::class)

      describe("Min-visitation override for recently created notes").config(
        isIntegTestEnabled(),
      ) {

        for (i in 1..3) {
          describe("Running recently created test iteration #$i") {
            // Pre-create a note that we will switch to and make sure it was indexed.
            val preCreated = kernel.createNewNote("preCreated-$i")
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Let's record a visit event for the preCreated note
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = preCreated.filePath,
                action = FOCUS,
                timestampMillisSinceEpoch = currentMillis(),
              ),
            )
            delay(1) // to make sure we increase millis.

            kernel.getByIdOrThrow(preCreated.id)

            val newlyCreated =
              kernel.createNewNote(
                "newly-created-recently-$i",
                // Don't trigger any events to make sure that visit history service is able to process
                // an event that is not yet resolved.
                eventStrategy = NoteMutator.EventStrategy.NONE,
              )
            // Let's make sure we didn't accidentally index the note
            kernel.awaitZeroOutstandingEventsWithoutDelay()
            kernel.getByIdOrNull(newlyCreated.id) shouldBe null

            // Ok now let's enqueue the visitation event for the newly created note.
            // Since the note was just created, it should be tracked as "recently created"
            // and the min visitation threshold should be overridden to 0.
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = newlyCreated.filePath,
                action = FOCUS,
                timestampMillisSinceEpoch = currentMillis(),
              ),
            )

            delay(1)

            // Switch focus to preCreated note (this will auto-unfocus newlyCreated)
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = preCreated.filePath,
                action = FOCUS,
                timestampMillisSinceEpoch = currentMillis(),
              ),
            )
            delay(1)
            kernel.visitHistoryService.enqueueUnresolvedEvent(
              UnresolvedPendingVisitEvent(
                path = preCreated.filePath,
                action = VisitAction.UNFOCUS,
                timestampMillisSinceEpoch = currentMillis(),
              ),
            )
            kernel.visitHistoryService.awaitUnfocusWriteCompletion()
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            it("newlyCreated note should have visit history pair, as it was FOCUSED while recently created") {
              AsgardAwaitility
                .wait()
                .atMost(2.seconds)
                .pollDelay(50.milliseconds)
                .until {
                  runBlocking {
                    // Expect 1 pair (FOCUS + auto-UNFOCUS when switching to preCreated)
                    kernel.getPairsForNoteForCurrentUser(newlyCreated.id).size == 1
                  }
                }
            }
            // Delay for the next iteration.
            delay(1)
          }
        }
      }

      // Note: Min-visitation threshold for non-recently-created notes is tested in
      // VisitHistory_MinVisitedThreshold_Default_IntegTest which uses NoOpRecentlyCreatedNoteTracker
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            // Turn off file watcher for these tests, so that we can have finer control
            // of how events are being processed and makes it easier to expose race conditions,
            // where there is no note.
            fileWatcherFactory = FakeFileWatcherFactory(),
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl
                    .defaultForTests()
                    .withMinVisitHistoryThreshold(500.milliseconds),
                // Use real tracker with 10s TTL for this test
                recentlyCreatedNoteTracker = RecentlyCreatedNoteTrackerImpl.create(10.seconds),
              ),
          ),
      ),
  )
