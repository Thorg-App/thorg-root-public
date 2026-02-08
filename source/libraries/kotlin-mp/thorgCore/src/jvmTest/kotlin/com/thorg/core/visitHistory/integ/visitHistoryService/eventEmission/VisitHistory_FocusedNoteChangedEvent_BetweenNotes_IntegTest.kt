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
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Integration tests for [FocusedNoteChangedEvent] emission when switching between notes.
 *
 * Tests that when focus changes from one note to another (without explicit unfocus),
 * the [FocusedNoteChangedEvent] is properly emitted with the previous note's ID.
 */
@OptIn(ExperimentalKotest::class)
class VisitHistory_FocusedNoteChangedEvent_BetweenNotes_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(VisitHistory_FocusedNoteChangedEvent_BetweenNotes_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("FocusedNoteChangedEvent emission on note switch") {

          describe("GIVEN two notes and a test listener for FocusedNoteChangedEvent") {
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

            val note1 = kernel.testNoteFactory.createTestNote("focus-change-between-notes-1").note
            val note2 = kernel.testNoteFactory.createTestNote("focus-change-between-notes-2").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            describe("AND note1 is focused") {
              val recordedMillisProvider = RecordingCurrentMillisProvider()
              val note1FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()

              kernel.visitHistoryService.enqueueUnresolvedEvent(
                UnresolvedPendingVisitEvent(
                  path = note1.filePath,
                  action = VisitAction.FOCUS,
                  timestampMillisSinceEpoch = note1FocusTime,
                ),
              )

              // Wait for first focus event to propagate using polling
              AsgardAwaitility
                .wait()
                .atMost(2.seconds)
                .pollDelay(10.milliseconds)
                .until {
                  runBlocking {
                    kernel.awaitZeroOutstandingEventsWithoutDelay()
                    mutex.withLock { receivedEvents.size >= 1 }
                  }
                }

              describe("WHEN note2 is focused (without unfocusing note1)") {
                val note2FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()

                kernel.visitHistoryService.enqueueUnresolvedEvent(
                  UnresolvedPendingVisitEvent(
                    path = note2.filePath,
                    action = VisitAction.FOCUS,
                    timestampMillisSinceEpoch = note2FocusTime,
                  ),
                )

                it("THEN two FocusedNoteChangedEvent events should be emitted") {
                  // Wait for second focus event to propagate using polling
                  AsgardAwaitility
                    .wait()
                    .atMost(2.seconds)
                    .pollDelay(10.milliseconds)
                    .until {
                      runBlocking {
                        kernel.awaitZeroOutstandingEventsWithoutDelay()
                        mutex.withLock { receivedEvents.size == 2 }
                      }
                    }

                  mutex.withLock {
                    receivedEvents.shouldHaveSize(2)
                  }
                }

                it("THEN first event should have previousNoteId=null and newNoteId=note1") {
                  mutex.withLock {
                    receivedEvents[0].previousNoteId shouldBe null
                    receivedEvents[0].newNoteId shouldBe note1.id
                  }
                }

                it("THEN second event should have previousNoteId=note1 and newNoteId=note2") {
                  mutex.withLock {
                    receivedEvents[1].previousNoteId shouldBe note1.id
                    receivedEvents[1].newNoteId shouldBe note2.id
                  }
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
