package com.thorg.core.orchestration.events.impl

import com.asgard.core.data.SerializableThrowable
import com.asgard.core.data.toSerializableThrowable
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventListenerImpl
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.data.InstantiationErrorEvent
import com.thorg.core.orchestration.events.data.SearchReadyEvent
import com.thorg.core.orchestration.events.toInstantiationErrorEvent
import com.thorg.core.testutil.TF
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(EventSystemImplTest::class)
}

class CountingEventListener(
  override val sourceComponentName: String,
  override val eventTypes: Set<EventType>,
) : EventListener {
  var firedCount = 0

  override suspend fun areThereEventsOutsideOfEventHandler(): Boolean = false

  override val eventHandler: suspend (rawEvent: Event) -> Unit
    get() = {
      firedCount++
    }

  override fun toString(): String = "CountingEventListener('$sourceComponentName',listeningFor=$eventTypes, firedCount=$firedCount)"
}

class EventSystemImplTest :
  AsgardDescribeSpec(
    {

      describe("GIVEN event system with multiple event listeners registered") {

        val eventSystem = eventSystemImpl()

        var source1_InstantiationError_Event1FiredCount = 0
        var source1_InstantationError_PayloadValue: SerializableThrowable? = null

        eventSystem.registerToListenForEvent(
          EventListenerImpl(
            "source-1",
            setOf(EventType.InstantiationError),
          ) { rawEvent ->
            val event = rawEvent.toInstantiationErrorEvent()

            source1_InstantiationError_Event1FiredCount++
            source1_InstantationError_PayloadValue = event.error
          },
        )

        val source1_LookUpReaderListener =
          CountingEventListener(
            "source-1",
            setOf(EventType.SearchReady),
          )
        eventSystem.registerToListenForEvent(source1_LookUpReaderListener)

        val source2_LookupReaderListener =
          CountingEventListener(
            "source-2",
            setOf(EventType.SearchReady),
          )
        eventSystem.registerToListenForEvent(source2_LookupReaderListener)

        describe("WHEN an event is fired") {

          emitEventAndWait(eventSystem, SearchReadyEvent())

          it("Notify all listeners for that event type (A)") {
            source1_LookUpReaderListener.firedCount shouldBe 1
            source2_LookupReaderListener.firedCount shouldBe 1
          }

          it("dont notify listeners of other event type") {
            source1_InstantiationError_Event1FiredCount shouldBe 0
          }
        }

        describe("WHEN event is fired with payload") {
          val error = AsgardBaseException("some error").toSerializableThrowable()
          eventSystem.enqueueEventForEmission(InstantiationErrorEvent(error))

          eventSystem.awaitZeroOutstandingEventsNoMinDelay(1.seconds)

          it("Notify all listeners for that event type (B)") {
            source1_InstantiationError_Event1FiredCount shouldBe 1
          }

          it("Pass the payload to the listeners by checking the value from the event") {
            source1_InstantationError_PayloadValue shouldBe error
          }
        }
      }

      describe("GIVEN event system with one event listener throwing an ERROR and another happy listener") {
        val eventSystem = eventSystemImpl()

        eventSystem.registerToListenForEvent(
          EventListenerImpl(
            "throwing-listener",
            setOf(EventType.SearchReady),
          ) { throw AsgardBaseException("some error") },
        )

        val happyListener =
          CountingEventListener(
            "happy-listener",
            setOf(EventType.SearchReady),
          )
        eventSystem.registerToListenForEvent(happyListener)

        describe("WHEN an event is fired") {
          eventSystem.enqueueEventForEmission(SearchReadyEvent())
          delay(10)
          it("Happy listener is notified even though error listener threw") {
            happyListener.firedCount shouldBe 1
          }
        }
      }

      describe("GIVEN single event listener listening to two different events") {
        val eventSystem = eventSystemImpl()
        val listener =
          CountingEventListener(
            "source-1",
            setOf(EventType.SearchReady, EventType.InstantiationError),
          )
        it("fires a single time when first EventType emitted") {
          eventSystem.registerToListenForEvent(listener)

          emitEventAndWait(eventSystem, SearchReadyEvent())

          listener.firedCount shouldBe 1
        }
        it("fires a single time when second EventType emitted") {
          emitEventAndWait(eventSystem, InstantiationErrorEvent(AsgardBaseException("some error")))

          listener.firedCount shouldBe 2
        }
      }

      describe("WHEN unregistered") {
        it("Do no receive events") {
          val eventSystem = eventSystemImpl()
          val listener =
            CountingEventListener(
              "source-1",
              setOf(EventType.SearchReady),
            )
          eventSystem.registerToListenForEvent(listener)

          eventSystem.unregisterEventListener(listener)

          emitEventAndWait(eventSystem, SearchReadyEvent())

          listener.firedCount shouldBe 0
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        /** We are using instantiation error events in this test which log an error. Hence, turning
         *  off the verification of post test out line levels. In the future can refactor this test
         *  to use a different event type.*/
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DONT_VERIFY,
      ),
  )

private fun eventSystemImpl() = EventSystemImpl(TF.outFactory, TF.scope)

suspend fun emitEventAndWait(
  eventSystem: EventSystemImpl,
  event: Event,
) {
  eventSystem.enqueueEventForEmission(event)

  eventSystem.awaitZeroOutstandingEventsNoMinDelay(1.seconds)
}
