package com.thorg.server.sse

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.thorg.core.shared.sse.NoteInFocusSseEvent
import com.thorg.core.shared.sse.SseConnectedEvent
import com.thorg.core.shared.sse.SseErrorEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseHeartbeatEvent
import com.thorg.core.shared.sse.SseEventId
import com.thorg.core.shared.sse.MarkdownContentChangedSseEvent
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueSseEvent
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueType
import com.thorg.core.shared.sse.SseIntegTestEvent
import com.thorg.core.shared.sse.SseEventTypes
import com.thorg.core.shared.sse.SseStreamId
import io.micronaut.http.sse.Event
import io.micronaut.serde.annotation.SerdeImport
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking
import reactor.core.publisher.Flux
import java.time.Duration

/**
 * Builds SSE Flux streams with standardized error handling and logging.
 *
 * Encapsulates common SSE stream logic: heartbeats, event mapping, error handling,
 * and lifecycle logging.
 *
 * See [SseEventBroadcaster] KDoc for rationale on Flux vs Flow choice.
 */
// Register KMP shared SSE classes for Micronaut Serde serialization.
// These classes use @Serializable (kotlinx) but need @SerdeImport for Micronaut's JSON encoder.
@SerdeImport(SseConnectedEvent::class)
@SerdeImport(SseErrorEvent::class)
@SerdeImport(SseHeartbeatEvent::class)
@SerdeImport(NoteInFocusSseEvent::class)
@SerdeImport(SseIntegTestEvent::class)
@SerdeImport(MarkdownContentChangedSseEvent::class)
@SerdeImport(NativeEditorFrontmatterIssueSseEvent::class)
@SerdeImport(NativeEditorFrontmatterIssueType::class)
@SerdeImport(SseEventId::class)
@Singleton
class SseFluxBuilder(
    private val broadcaster: SseEventBroadcaster,
    private val eventIdFactory: SseEventIdFactory,
) {
    companion object {
        /**
         * Heartbeat interval for SSE keep-alive messages.
         *
         * 15 seconds chosen as a conservative value that works well with:
         * - Most proxy timeouts (typically 30-60s)
         * - Browser implementations
         * - Network idle detection
         *
         * Internal visibility for testing configuration correctness.
         */
        internal val HEARTBEAT_INTERVAL: Duration = Duration.ofSeconds(15)
    }

    /**
     * Creates an SSE stream with heartbeats, error handling, and lifecycle logging.
     *
     * Emits an initial SseConnectedEvent immediately when the Flux is subscribed.
     * This allows clients to detect when the subscription is fully wired up and ready
     * to receive events (solving the race condition where HTTP headers arrive before
     * the Reactor subscription is active).
     *
     * @param streamId The SSE stream identifier
     * @param requestId The HTTP request ID for correlation in logs
     * @param out The Out instance for logging (owned by caller)
     */
    fun build(streamId: SseStreamId, requestId: String, out: Out): Flux<Event<SseEvent>> {
        // Log stream start (centralized here for DRY - controllers just delegate)
        runBlocking {
            out.info(
                "sse_stream_started",
                Val(requestId, ValType.HTTP_REQUEST_ID),
                Val(streamId.name, ValType.SSE_STREAM_ID),
            )
        }

        // Initial "connected" event signals that the Flux subscription is ready.
        // This fires immediately when subscribed, before any business events or heartbeats.
        val connectedEvent = SseConnectedEvent(
            eventId = eventIdFactory.nextId(streamId),
            timestampEventCreatedMillis = System.currentTimeMillis(),
        )
        val connected: Flux<Event<SseEvent>> = Flux.just(
            Event.of<SseEvent>(connectedEvent)
                .id(connectedEvent.eventId.toString())
                .name(SseEventTypes.CONNECTED)
        )

        // Heartbeats keep connections alive (prevents proxy/browser timeouts).
        val heartbeat: Flux<Event<SseEvent>> = Flux.interval(HEARTBEAT_INTERVAL)
            .map {
                val heartbeatEvent = SseHeartbeatEvent(
                    eventId = eventIdFactory.nextId(streamId),
                    timestampEventCreatedMillis = System.currentTimeMillis(),
                )
                Event.of<SseEvent>(heartbeatEvent)
                    .id(heartbeatEvent.eventId.toString())
                    .name(SseEventTypes.HEARTBEAT)
            }

        val events: Flux<Event<SseEvent>> = broadcaster.subscribe(streamId)
            .map { event ->
                Event.of(event)
                    .id(event.eventId.toString())
                    .name(event.eventType)
            }

        // Concat ensures "connected" is emitted first, then merge events and heartbeats
        return Flux.concat(connected, Flux.merge(events, heartbeat))
            .doOnComplete {
                runBlocking {
                    out.info("sse_stream_closed", Val(requestId, ValType.HTTP_REQUEST_ID))
                }
            }
            .doOnCancel {
                runBlocking {
                    out.info("sse_stream_closed", Val(requestId, ValType.HTTP_REQUEST_ID))
                }
            }
            .doOnError { e ->
                runBlocking {
                    out.error(
                        "sse_stream_error",
                        Val(requestId, ValType.HTTP_REQUEST_ID),
                        Val(e, ValType.THROWABLE_KT),
                    )
                }
            }
            .onErrorResume { e ->
                // Send error event to client before completing the stream
                val errorEvent = SseErrorEvent(
                    eventId = eventIdFactory.nextId(streamId),
                    timestampEventCreatedMillis = System.currentTimeMillis(),
                    code = "stream_error",
                    message = e.message ?: "Unknown error",
                )
                Flux.just(
                    Event.of<SseEvent>(errorEvent)
                        .id(errorEvent.eventId.toString())
                        .name(SseEventTypes.ERROR)
                )
            }
    }
}
