package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event signaling the stream subscription is fully active.
 *
 * Emitted immediately when the Flux is subscribed, before any business events.
 * Solves the race condition where HTTP headers arrive before the Reactor
 * subscription is fully wired up - clients can wait for this event to know
 * events won't be lost.
 */
@OmniExport
@Serializable
data class SseConnectedEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    override val eventType: String = SseEventTypes.CONNECTED,
) : SseEvent
