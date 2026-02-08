package com.thorg.server.sse

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.Event
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId

/**
 * Translates internal ThorgKernel events to SSE events for specific streams.
 *
 * Implement this interface to add new event types to the SSE broadcast system
 * without modifying the core bridge logic (OCP).
 *
 * Design Note: This abstraction is justified by upcoming planned additions to the SSE event system,
 * including markdown content change events. The translator pattern enables adding new event types
 * without modifying the bridge.
 *
 * @param E The specific Event subtype this translator handles
 */
interface SseEventTranslator<E : Event> {
    /** The event type this translator handles. */
    val eventType: EventType

    /**
     * Determines the SSE streams this event should be broadcast to.
     *
     * @param event The event to determine target streams for
     * @return The set of streams to broadcast to
     */
    fun targetStreamsFor(event: E): Set<SseStreamId>

    /**
     * Translate the internal event to an SSE event.
     *
     * @param event The internal event to translate
     * @param streamId The target stream for this translation
     * @param eventIdFactory Factory for generating SSE event IDs
     * @return The SSE event to broadcast
     */
    fun translate(
        event: E,
        streamId: SseStreamId,
        eventIdFactory: SseEventIdFactory,
    ): SseEvent
}
