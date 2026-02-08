package com.thorg.core.orchestration.events.impl

import com.asgard.core.threading.coordination.CountingLatch
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.UnitTestEvent
import com.thorg.core.testutil.TF
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Test to verify that EventSystemImpl correctly identifies outstanding events in listeners.
 */
class EventSystemOutstandingEventsTest :
  AsgardDescribeSpec({
    var eventSystem: EventSystem? = null

    beforeEach {
      eventSystem = EventSystemImpl(outFactory, TF.scope)
    }

    afterEach {
      // Ensure all tests properly close the event system
      eventSystem?.close()
      eventSystem = null
    }

    describe("GIVEN an EventSystem with event listeners") {
      context("WHEN an EventListener reports it has outstanding events") {
        it("THEN areThereOutstandingEvents returns true") {

          var hasOutstandingEvents = true
          // GIVEN an event listener that reports it has outstanding events
          val mockEventListener =
            TestEventListener(
              sourceComponentName = "TestEventListener",
              eventTypes = setOf(EventType.All),
              hasOutstandingEventsProvider = { hasOutstandingEvents },
            )

          // WHEN the event listener is registered
          eventSystem!!.registerToListenForEvent(mockEventListener)

          try {
            // THEN the event system reports that there are outstanding events
            assertSoftly {
              withClue("THEN the event system reports that there are outstanding events") {
                eventSystem!!.areThereOutstandingEvents() shouldBe true
              }
            }
          } finally {
            // Set to false to allow the event system to close gracefully in after test.
            hasOutstandingEvents = false
          }
        }
      }

      context("WHEN no event listeners have outstanding events") {
        it("THEN areThereOutstandingEvents returns false") {
          // GIVEN an event listener that reports it has no outstanding events
          val mockEventListener =
            TestEventListener(
              sourceComponentName = "TestEventListener",
              eventTypes = setOf(EventType.All),
              hasOutstandingEventsProvider = { false },
            )

          // WHEN the event listener is registered
          eventSystem!!.registerToListenForEvent(mockEventListener)

          // THEN the event system reports that there are no outstanding events
          assertSoftly {
            withClue("THEN the event system reports that there are no outstanding events") {
              eventSystem!!.areThereOutstandingEvents() shouldBe false
            }
          }
        }
      }

      context("WHEN events are being processed") {
        it("THEN areThereOutstandingEvents returns true until processing completes") {
          // GIVEN an event listener that initially has no pending events
          val processingLatch = CountingLatch()
          val eventHandled = AtomicBoolean(false)

          val testEventListener =
            TestEventListener(
              sourceComponentName = "TestEventListener",
              eventTypes = setOf(EventType.EventForUnitTest),
              hasOutstandingEventsProvider = { processingLatch.getPendingCount() > 0 },
              // Event handler that holds the event for processing
              eventHandler = { _ ->
                processingLatch.increment()
                try {
                  // Simulate some processing time
                  delay(100)
                  eventHandled.set(true)
                } finally {
                  processingLatch.decrement()
                }
              },
            )

          // WHEN the event listener is registered
          eventSystem!!.registerToListenForEvent(testEventListener)

          // AND an event is emitted
          val unitTestEvent = UnitTestEvent(message = "test")
          eventSystem!!.enqueueEventForEmission(unitTestEvent)

          // Wait a small amount of time to ensure the event is registered in the system
          delay(10)

          // THEN the event system reports that there are outstanding events
          assertSoftly {
            withClue("THEN the event system reports that there are outstanding events during processing") {
              eventSystem!!.areThereOutstandingEvents() shouldBe true
            }
          }

          // WHEN all events are processed
          while (eventSystem!!.areThereOutstandingEvents()) {
            delay(10)
          }

          // THEN the event system reports that there are no outstanding events
          assertSoftly {
            withClue("THEN the event system reports that there are no outstanding events after processing") {
              eventSystem!!.areThereOutstandingEvents() shouldBe false
            }
            withClue("THEN the event was actually handled") {
              eventHandled.get() shouldBe true
            }
          }
        }
      }

      context("WHEN events are added to the channel but not yet processed") {
        it("THEN areThereOutstandingEvents returns true") {
          // GIVEN a slow event listener that delays processing
          val eventProcessed = AtomicBoolean(false)
          val processingDelay = 200L // ms

          val slowEventListener =
            TestEventListener(
              sourceComponentName = "SlowEventListener",
              eventTypes = setOf(EventType.EventForUnitTest),
              hasOutstandingEventsProvider = { false }, // Listener itself doesn't report outstanding events
              eventHandler = { _ ->
                // Simulate slow processing
                delay(processingDelay)
                eventProcessed.set(true)
              },
            )

          eventSystem!!.registerToListenForEvent(slowEventListener)

          // WHEN an event is emitted
          val unitTestEvent = UnitTestEvent(message = "test")
          eventSystem!!.enqueueEventForEmission(unitTestEvent)

          // THEN immediately after emission, there should be outstanding events in the system
          assertSoftly {
            withClue("THEN immediately after emission, there should be outstanding events in the system") {
              eventSystem!!.areThereOutstandingEvents() shouldBe true
            }
            withClue("THEN event hasn't been processed yet") {
              eventProcessed.get() shouldBe false
            }
          }

          // WHEN we wait for the event to be processed
          delay(processingDelay + 50) // Wait a bit longer than the processing delay

          // THEN there should be no more outstanding events
          assertSoftly {
            withClue("THEN there should be no more outstanding events after processing") {
              eventSystem!!.areThereOutstandingEvents() shouldBe false
            }
            withClue("THEN event has been processed") {
              eventProcessed.get() shouldBe true
            }
          }
        }
      }

      context("WHEN the event system is closed") {
        it("THEN it waits for all outstanding events to be processed") {
          // GIVEN a listener with processing delay
          val eventProcessingCount = AtomicInteger(0)
          val processingDelay = 15L // ms

          val slowEventListener =
            TestEventListener(
              sourceComponentName = "SlowEventListener",
              eventTypes = setOf(EventType.EventForUnitTest),
              hasOutstandingEventsProvider = { false },
              eventHandler = { _ ->
                eventProcessingCount.incrementAndGet()
                delay(processingDelay)
              },
            )

          eventSystem!!.registerToListenForEvent(slowEventListener)

          // WHEN multiple events are emitted
          repeat(3) { i ->
            val unitTestEvent = UnitTestEvent(message = "test-$i")
            eventSystem!!.enqueueEventForEmission(unitTestEvent)
          }

          // AND the system is closed
          eventSystem!!.close()

          // THEN all events should have been processed
          assertSoftly {
            withClue("THEN all events should have been processed (count = 3)") {
              eventProcessingCount.get() shouldBe 3
            }
            withClue("THEN no outstanding events should remain after closing") {
              eventSystem!!.areThereOutstandingEvents() shouldBe false
            }
          }
        }
      }
    }
  }) {
  /**
   * A simple implementation of EventListener for testing purposes that can
   * simulate having outstanding events.
   */
  private class TestEventListener(
    override val sourceComponentName: String,
    override val eventTypes: Set<EventType>,
    private val hasOutstandingEventsProvider: () -> Boolean,
    override val eventHandler: suspend (rawEvent: Event) -> Unit = { _ -> },
  ) : EventListener {
    override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = hasOutstandingEventsProvider()
  }
}
