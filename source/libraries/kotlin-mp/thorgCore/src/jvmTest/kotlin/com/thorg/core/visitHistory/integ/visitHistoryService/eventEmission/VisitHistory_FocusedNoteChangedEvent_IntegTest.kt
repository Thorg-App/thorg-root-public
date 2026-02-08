package com.thorg.core.visitHistory.integ.visitHistoryService.eventEmission

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.orchestration.events.EventListenerImpl
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.FocusedNoteChangedEvent
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import com.asgard.testTools.awaitility.AsgardAwaitility
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Integration tests for [FocusedNoteChangedEvent] emission.
 *
 * Tests that when focus changes (from no note or from another note), the
 * [FocusedNoteChangedEvent] is properly emitted through the event system.
 */
@OptIn(ExperimentalKotest::class)
class VisitHistory_FocusedNoteChangedEvent_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(VisitHistory_FocusedNoteChangedEvent_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("FocusedNoteChangedEvent emission") {

          describe("GIVEN a test listener for FocusedNoteChangedEvent") {
            val mutex = Mutex()
            val receivedEvents = mutableListOf<FocusedNoteChangedEvent>()

            val testListener = EventListenerImpl(
              sourceComponentName = "test-focused-note-listener",
              eventTypes = setOf(EventType.FocusedNoteChanged),
            ) { rawEvent: Event ->
              val event = rawEvent as FocusedNoteChangedEvent
              mutex.withLock {
                receivedEvents.add(event)
              }
            }

            kernel.registerEventListener(testListener)

            describe("WHEN focusing on a note from no note") {
              val note1 = kernel.testNoteFactory.createTestNote("focused-note-changed-event-test-1").note
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              val recordedMillisProvider = RecordingCurrentMillisProvider()
              val focusTime = recordedMillisProvider.getCurrentMillisAndRecord()

              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note1.filePath,
                  action = VisitAction.FOCUS,
                  timestampMillisSinceEpoch = focusTime,
                ),
              )

              it("THEN FocusedNoteChangedEvent should be emitted with previousNoteId=null") {
                // Wait for event to propagate using polling instead of blind delay
                AsgardAwaitility
                  .wait()
                  .atMost(2.seconds)
                  .pollDelay(10.milliseconds)
                  .until {
                    runBlocking {
                      kernel.awaitZeroOutstandingEventsWithoutDelay()
                      mutex.withLock { receivedEvents.size == 1 }
                    }
                  }

                mutex.withLock {
                  receivedEvents.shouldHaveSize(1)
                  receivedEvents[0].previousNoteId.shouldBeNull()
                  receivedEvents[0].newNoteId shouldBe note1.id
                }
              }
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl
                    .defaultForTests()
                    .withMinVisitHistoryThreshold(1.milliseconds),
              ),
          ),
      ),
  )
