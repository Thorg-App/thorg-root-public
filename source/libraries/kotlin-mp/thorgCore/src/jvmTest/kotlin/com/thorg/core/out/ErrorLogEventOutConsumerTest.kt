@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core.out

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.out.LogLevel
import com.asgard.core.out.OutFactory
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.platform.AppRuntime
import com.asgard.core.threading.extensions.namedChildScope
import com.asgard.core.threading.scope.TopCoroutineScope
import com.asgard.testTools.describe_spec.AfterTestLogLevelVerifyConfig
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.orchestration.events.EventListener
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.ErrorLoggedEvent
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.orchestration.events.impl.EventSystemImpl
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.time.Duration.Companion.seconds

class ErrorLogEventOutConsumerTest :
  AsgardDescribeSpec(
    body = {
      describe("ErrorLogEventOutConsumer before hook") {
        it("WHEN ERROR logged THEN event is cached") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val outDataLine = createOutDataLine(LogLevel.ERROR, "Test error message")

          // WHEN
          consumer.consume(outDataLine)

          // THEN - Cannot inspect cache directly, but we can verify by hooking
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )

          consumer.hookEventSystem(eventSystem)
          // Give events time to be processed
          waitForEvents(eventSystem)

          capturedEvents shouldHaveSize 1
          capturedEvents[0].logLine.message shouldBe "Test error message"
          capturedEvents[0].logLine.logLevel shouldBe "error"
        }

        it("WHEN FATAL logged THEN event is cached") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val outDataLine = createOutDataLine(LogLevel.FATAL, "Fatal error")

          // WHEN
          consumer.consume(outDataLine)

          // THEN - Verify by hooking
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )

          consumer.hookEventSystem(eventSystem)
          waitForEvents(eventSystem)

          capturedEvents shouldHaveSize 1
          capturedEvents[0].logLine.message shouldBe "Fatal error"
          capturedEvents[0].logLine.logLevel shouldBe "fatal"
        }

        it("WHEN DATA_ERROR logged THEN event is NOT cached") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val outDataLine = createOutDataLine(LogLevel.DATA_ERROR, "Data error")

          // WHEN
          consumer.consume(outDataLine)

          // THEN - Verify no events by hooking
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )

          consumer.hookEventSystem(eventSystem)
          waitForEvents(eventSystem)

          capturedEvents.shouldBeEmpty()
        }

        it("WHEN WARN logged THEN event is NOT cached") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val outDataLine = createOutDataLine(LogLevel.WARN, "Warning message")

          // WHEN
          consumer.consume(outDataLine)

          // THEN
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )

          consumer.hookEventSystem(eventSystem)
          waitForEvents(eventSystem)

          capturedEvents.shouldBeEmpty()
        }

        it("WHEN INFO logged THEN event is NOT cached") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val outDataLine = createOutDataLine(LogLevel.INFO, "Info message")

          // WHEN
          consumer.consume(outDataLine)

          // THEN
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )

          consumer.hookEventSystem(eventSystem)
          waitForEvents(eventSystem)

          capturedEvents.shouldBeEmpty()
        }
      }

      describe("ErrorLogEventOutConsumer after hook") {
        it("WHEN cached events exist THEN they are flushed on hook") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          consumer.consume(createOutDataLine(LogLevel.ERROR, "Error 1"))
          consumer.consume(createOutDataLine(LogLevel.FATAL, "Error 2"))
          consumer.consume(createOutDataLine(LogLevel.ERROR, "Error 3"))

          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )

          // WHEN
          consumer.hookEventSystem(eventSystem)
          waitForEvents(eventSystem)

          // THEN
          capturedEvents shouldHaveSize 3
          capturedEvents[0].logLine.message shouldBe "Error 1"
          capturedEvents[1].logLine.message shouldBe "Error 2"
          capturedEvents[2].logLine.message shouldBe "Error 3"
        }

        it("WHEN new ERROR logged after hook THEN event is emitted directly") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )
          consumer.hookEventSystem(eventSystem)

          // WHEN
          consumer.consume(createOutDataLine(LogLevel.ERROR, "Direct error"))
          waitForEvents(eventSystem)

          // THEN
          capturedEvents shouldHaveSize 1
          capturedEvents[0].logLine.message shouldBe "Direct error"
        }

        it("WHEN new FATAL logged after hook THEN event is emitted directly") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )
          consumer.hookEventSystem(eventSystem)

          // WHEN
          consumer.consume(createOutDataLine(LogLevel.FATAL, "Direct fatal"))
          waitForEvents(eventSystem)

          // THEN
          capturedEvents shouldHaveSize 1
          capturedEvents[0].logLine.message shouldBe "Direct fatal"
        }

        it("WHEN non-error levels logged after hook THEN no events emitted") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )
          consumer.hookEventSystem(eventSystem)

          // WHEN
          consumer.consume(createOutDataLine(LogLevel.INFO, "Info"))
          consumer.consume(createOutDataLine(LogLevel.WARN, "Warn"))
          consumer.consume(createOutDataLine(LogLevel.DATA_ERROR, "Data error"))
          waitForEvents(eventSystem)

          // THEN
          capturedEvents.shouldBeEmpty()
        }
      }

      describe("ErrorLogEventOutConsumer cache overflow") {
        it("WHEN more than 100 errors logged before hook THEN excess events are dropped") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()

          // WHEN - Log 105 errors
          repeat(105) { i ->
            consumer.consume(createOutDataLine(LogLevel.ERROR, "Error $i"))
          }

          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )
          consumer.hookEventSystem(eventSystem)
          waitForEvents(eventSystem)

          // THEN - Only 100 events were cached, 5 dropped
          capturedEvents shouldHaveSize 100
          consumer.getDroppedEventCount() shouldBe 5
        }
      }

      describe("ErrorLogEventOutConsumer double hook") {
        it("WHEN hookEventSystem called twice THEN throws IllegalArgumentException") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          consumer.consume(createOutDataLine(LogLevel.ERROR, "Cached error"))

          val eventSystem1 = createEventSystem(outFactory)
          val capturedEvents1 = mutableListOf<ErrorLoggedEvent>()
          eventSystem1.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener1"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents1.add(event as ErrorLoggedEvent)
              }
            },
          )

          val eventSystem2 = createEventSystem(outFactory)

          // WHEN - First hook succeeds
          consumer.hookEventSystem(eventSystem1)
          waitForEvents(eventSystem1)

          // THEN - First EventSystem received the cached event
          capturedEvents1 shouldHaveSize 1

          // AND - Second hook throws
          io.kotest.assertions.throwables.shouldThrow<IllegalArgumentException> {
            consumer.hookEventSystem(eventSystem2)
          }

          // AND - New events still go to first EventSystem
          consumer.consume(createOutDataLine(LogLevel.ERROR, "New error"))
          waitForEvents(eventSystem1)

          capturedEvents1 shouldHaveSize 2
        }
      }

      describe("ErrorLogEventOutConsumer circular recursion protection") {
        /**
         * This test verifies that no circular recursion occurs when ErrorLoggedEvent is emitted.
         *
         * The potential recursion chain:
         * 1. Error logged → ErrorLogEventOutConsumer creates ErrorLoggedEvent
         * 2. EventSystem processes ErrorLoggedEvent and logs it
         * 3. If the log level for ErrorLoggedEvent was ERROR → step 1 repeats → infinite loop
         *
         * This is prevented by EventType.getEventLogLevel() returning LogLevel.WARN for error events.
         *
         * To verify this test works correctly:
         * 1. Temporarily change EventType.kt line ~94 from LogLevel.WARN to LogLevel.ERROR
         * 2. Run this test - it should timeout/fail
         * 3. Revert the change
         *
         * @see EventType.getEventLogLevel
         * @see com.asgard.core.annotation.AnchorPoint("anchor_point.N74PhnlunXyXFlJCkOxKuov7.E")
         */
        it("WHEN error emitted through consumer hooked to EventSystem THEN no circular recursion (completes within 1s)") {
          // GIVEN - Create ErrorLogEventOutConsumer that's part of the OutFactory
          val errorLogEventOutConsumer = ErrorLogEventOutConsumer()

          // Create OutFactory with our consumer so EventSystem's logging goes through it
          val outFactory =
            com.asgard.core.out.sink.core.console.AlmostDevNullOutFactory(
              logLevelProvider = com.asgard.core.out.LogLevelProvider.DEBUG,
              outConsumers = listOf(errorLogEventOutConsumer),
            )

          val dispatcherProvider = dispatcherProvider(AppRuntime.JVM_NON_MOBILE)
          val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory)
          val eventSystem =
            EventSystemImpl(
              outFactory,
              topCoroutineScope.namedChildScope("EventSystem"),
            )

          // Hook the consumer to EventSystem - now errors will be emitted as events,
          // and when EventSystem logs those events, the logs go through our consumer
          errorLogEventOutConsumer.hookEventSystem(eventSystem)

          // WHEN - Emit an error through the consumer
          errorLogEventOutConsumer.consume(createOutDataLine(LogLevel.ERROR, "Test error for recursion check"))

          // THEN - If there's no circular recursion, this should complete quickly.
          // If EventType.getEventLogLevel() returned ERROR instead of WARN, this would timeout.
          eventSystem.awaitZeroOutstandingEventsNoMinDelay(1.seconds)

          // If we get here, no circular recursion occurred - the test passes
        }
      }

      describe("ErrorLoggedEvent data") {
        it("WHEN event is created THEN all fields are populated correctly") {
          // GIVEN
          val consumer = ErrorLogEventOutConsumer()
          val eventSystem = createEventSystem(outFactory)
          val capturedEvents = mutableListOf<ErrorLoggedEvent>()
          eventSystem.registerToListenForEvent(
            object : EventListener {
              override suspend fun areThereEventsOutsideOfEventHandler() = false

              override val sourceComponentName = "TestListener"
              override val eventTypes = setOf(EventType.ErrorLogged)
              override val eventHandler: suspend (Event) -> Unit = { event ->
                capturedEvents.add(event as ErrorLoggedEvent)
              }
            },
          )
          consumer.hookEventSystem(eventSystem)

          val outDataLine =
            createOutDataLine(
              LogLevel.ERROR,
              "Test message",
              sourceClass = "com.example.TestClass",
            )

          // WHEN
          consumer.consume(outDataLine)
          waitForEvents(eventSystem)

          // THEN
          capturedEvents shouldHaveSize 1
          val event = capturedEvents[0]
          event.shouldBeInstanceOf<ErrorLoggedEvent>()
          event.logLine.logLevel shouldBe "error"
          event.logLine.message shouldBe "Test message"
          event.logLine.clazz shouldBe "com.example.TestClass"
          event.logLine.timestamp shouldBe outDataLine.timestamp
        }
      }
    },
    config =
      AsgardDescribeSpecConfig(
        afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DontAutoVerify,
      ),
  ) {
  companion object {
    private fun createEventSystem(outFactory: OutFactory): EventSystemImpl {
      val dispatcherProvider = dispatcherProvider(AppRuntime.JVM_NON_MOBILE)
      val topCoroutineScope = TopCoroutineScope.default(dispatcherProvider, outFactory)
      return EventSystemImpl(
        outFactory,
        topCoroutineScope.namedChildScope("EventSystem"),
      )
    }

    private fun createOutDataLine(
      logLevel: LogLevel,
      message: String,
      sourceClass: String = "TestClass",
    ): OutDataLine =
      OutDataLine(
        sequenceMetadata =
          OutDataLine.SequenceMetadata(
            timestamp =
              kotlin.time.Clock.System
                .now(),
            sequenceNumBackend = 0,
          ),
        clazz = sourceClass,
        logLevel = logLevel,
        message = message,
        values = emptyList(),
        threadInfo = null,
        requestId = null,
        pid = 12345,
      )

    private suspend fun waitForEvents(eventSystem: EventSystemImpl) {
      // Use EventSystem's built-in await mechanism instead of blind delays
      eventSystem.awaitZeroOutstandingEventsNoMinDelay(5.seconds)
    }
  }
}
