package com.thorg.server.sse

import com.asgard.core.out.LogLevel
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.AsgardDescribeSpecConfig
import com.thorg.core.shared.sse.SseErrorEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.core.shared.sse.SseStreamId
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveAtLeastSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.micronaut.http.sse.Event
import reactor.core.publisher.Flux
import reactor.core.publisher.Sinks
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Tests for SseFluxBuilder.
 *
 * Uses AsgardDescribeSpec with GIVEN/WHEN/THEN pattern per JVM-only test conventions.
 */
class SseFluxBuilderTest : AsgardDescribeSpec(
    config = AsgardDescribeSpecConfig(autoClearOutLinesAfterTest = true),
    body = {

    describe("SseFluxBuilder") {

        describe("GIVEN heartbeat configuration") {

            it("THEN HEARTBEAT_INTERVAL is 15 seconds") {
                // Verifies heartbeat is configured correctly without waiting for actual heartbeat.
                // Trusts Reactor's Flux.interval() - only need to verify our configuration.
                SseFluxBuilder.HEARTBEAT_INTERVAL shouldBe Duration.ofSeconds(15)
            }
        }

        describe("GIVEN an SseFluxBuilder with mock broadcaster") {
            val eventIdFactory = SseEventIdFactory(serverStartTimeMillis = 1705555200000L)

            describe("WHEN an event is published to the broadcaster") {

                it("THEN subscriber receives the event mapped to Micronaut Event") {
                    val mockBroadcaster = MockSseEventBroadcaster()
                    val fluxBuilder = SseFluxBuilder(mockBroadcaster, eventIdFactory)
                    val out = outFactory.getOutForClass(SseFluxBuilderTest::class)

                    val receivedEvents = mutableListOf<Event<SseEvent>>()
                    // Wait for 2 events: SseConnectedEvent (automatic) + NoteInFocusSseEvent (test)
                    val eventLatch = CountDownLatch(2)

                    val flux = fluxBuilder.build(SseStreamId.ThorgMainWebview, "test-request-id", out)
                    val disposable = flux.subscribe { event ->
                        if (event.data != null) {
                            receivedEvents.add(event)
                            eventLatch.countDown()
                        }
                    }

                    // Emit a test event
                    val testEvent = SseTestFactory.createNoteInFocusEvent(1L, "note-1", null)
                    mockBroadcaster.emit(testEvent)

                    // Wait for events to be received
                    eventLatch.await(2, TimeUnit.SECONDS)
                    disposable.dispose()

                    // First event should be SseConnectedEvent (emitted automatically on subscription)
                    receivedEvents shouldHaveAtLeastSize 2
                    receivedEvents.first().data!!.eventType shouldBe SseEventTypes.CONNECTED

                    // Second event should be our test event
                    val received = receivedEvents[1]
                    received.data shouldBe testEvent
                    received.id shouldBe testEvent.eventId.toString()
                    received.name shouldBe SseEventTypes.NOTE_IN_FOCUS
                }
            }

            describe("WHEN an error occurs in the stream") {

                it("THEN logs the error").config(
                    extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR))
                ) {
                    val errorBroadcaster = ErrorThrowingBroadcaster(RuntimeException("Test error"))
                    val fluxBuilder = SseFluxBuilder(errorBroadcaster, eventIdFactory)
                    val out = outFactory.getOutForClass(SseFluxBuilderTest::class)

                    val completeLatch = CountDownLatch(1)

                    val flux = fluxBuilder.build(SseStreamId.ThorgMainWebview, "test-request-id", out)
                    flux.doOnComplete { completeLatch.countDown() }
                        .subscribe()

                    // Wait for stream to complete
                    completeLatch.await(2, TimeUnit.SECONDS)

                    // Verify error was logged
                    val errorLogs = getOutLines().filter { it.logLevel == LogLevel.ERROR }
                    errorLogs shouldHaveAtLeastSize 1
                    errorLogs.first().message shouldBe "sse_stream_error"
                }

                it("THEN emits SseErrorEvent before completing").config(
                    extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR))
                ) {
                    val errorBroadcaster = ErrorThrowingBroadcaster(RuntimeException("Something went wrong"))
                    val fluxBuilder = SseFluxBuilder(errorBroadcaster, eventIdFactory)
                    val out = outFactory.getOutForClass(SseFluxBuilderTest::class)

                    val receivedEvents = mutableListOf<Event<SseEvent>>()
                    val completeLatch = CountDownLatch(1)

                    val flux = fluxBuilder.build(SseStreamId.ThorgMainWebview, "test-request-id", out)
                    flux.doOnComplete { completeLatch.countDown() }
                        .subscribe { event ->
                            if (event.data != null) {
                                receivedEvents.add(event)
                            }
                        }

                    // Wait for stream to complete
                    completeLatch.await(2, TimeUnit.SECONDS)

                    // Verify error event was emitted
                    receivedEvents shouldHaveAtLeastSize 1
                    val errorEvent = receivedEvents.last().data
                    errorEvent.shouldNotBeNull()
                    errorEvent.shouldBeInstanceOf<SseErrorEvent>()

                    val sseError = errorEvent as SseErrorEvent
                    sseError.code shouldBe "stream_error"
                    sseError.message shouldBe "Something went wrong"
                    sseError.eventType shouldBe SseEventTypes.ERROR
                }

                it("THEN error event has valid event ID").config(
                    extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR))
                ) {
                    val errorBroadcaster = ErrorThrowingBroadcaster(RuntimeException("Error"))
                    val fluxBuilder = SseFluxBuilder(errorBroadcaster, eventIdFactory)
                    val out = outFactory.getOutForClass(SseFluxBuilderTest::class)

                    val receivedEvents = mutableListOf<Event<SseEvent>>()
                    val completeLatch = CountDownLatch(1)

                    val flux = fluxBuilder.build(SseStreamId.ThorgMainWebview, "test-request-id", out)
                    flux.doOnComplete { completeLatch.countDown() }
                        .subscribe { event ->
                            if (event.data != null) {
                                receivedEvents.add(event)
                            }
                        }

                    completeLatch.await(2, TimeUnit.SECONDS)

                    val micronautEvent = receivedEvents.last()
                    val errorEvent = micronautEvent.data as SseErrorEvent
                    micronautEvent.id shouldBe errorEvent.eventId.toString()
                    micronautEvent.name shouldBe SseEventTypes.ERROR
                }

                it("THEN handles null exception message").config(
                    extensions = listOf(logCheckOverrideAllow(LogLevel.ERROR))
                ) {
                    val errorBroadcaster = ErrorThrowingBroadcaster(RuntimeException())
                    val fluxBuilder = SseFluxBuilder(errorBroadcaster, eventIdFactory)
                    val out = outFactory.getOutForClass(SseFluxBuilderTest::class)

                    val receivedEvents = mutableListOf<Event<SseEvent>>()
                    val completeLatch = CountDownLatch(1)

                    val flux = fluxBuilder.build(SseStreamId.ThorgMainWebview, "test-request-id", out)
                    flux.doOnComplete { completeLatch.countDown() }
                        .subscribe { event ->
                            if (event.data != null) {
                                receivedEvents.add(event)
                            }
                        }

                    completeLatch.await(2, TimeUnit.SECONDS)

                    val errorEvent = receivedEvents.last().data as SseErrorEvent
                    errorEvent.message shouldBe "Unknown error"
                }
            }

            describe("WHEN stream is canceled by subscriber (e.g., client disconnect)") {

                it("THEN logs stream closed") {
                    val mockBroadcaster = MockSseEventBroadcaster()
                    val fluxBuilder = SseFluxBuilder(mockBroadcaster, eventIdFactory)
                    val out = outFactory.getOutForClass(SseFluxBuilderTest::class)

                    val cancelLatch = CountDownLatch(1)

                    val flux = fluxBuilder.build(SseStreamId.ThorgMainWebview, "test-request-123", out)
                    val disposable = flux
                        .doOnCancel { cancelLatch.countDown() }
                        .subscribe()

                    // Simulate client disconnect by disposing the subscription
                    disposable.dispose()
                    cancelLatch.await(2, TimeUnit.SECONDS)

                    // Verify close was logged on cancel
                    val closeLogs = getOutLines().filter { it.message == "sse_stream_closed" }
                    closeLogs shouldHaveAtLeastSize 1
                }
            }
        }
    }
})

/**
 * Mock broadcaster that allows manual event emission for testing.
 */
private class MockSseEventBroadcaster : SseEventBroadcaster {
    private val sink = Sinks.many().multicast().onBackpressureBuffer<SseEvent>()

    override fun subscribe(streamId: SseStreamId): Flux<SseEvent> {
        return sink.asFlux()
    }

    override fun broadcast(streamId: SseStreamId, event: SseEvent) {
        sink.tryEmitNext(event)
    }

    fun emit(event: SseEvent) {
        sink.tryEmitNext(event)
    }

    fun complete() {
        sink.tryEmitComplete()
    }
}

/**
 * Broadcaster that immediately throws an error when subscribed.
 */
private class ErrorThrowingBroadcaster(
    private val error: Throwable,
) : SseEventBroadcaster {
    override fun subscribe(streamId: SseStreamId): Flux<SseEvent> {
        return Flux.error(error)
    }

    override fun broadcast(streamId: SseStreamId, event: SseEvent) {
        // Not used in error tests
    }
}
