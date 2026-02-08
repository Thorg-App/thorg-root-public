package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * Base contract for all SSE events sent to clients.
 *
 * Implementors must be data classes marked with @OmniExport and @Serializable.
 */
@OmniExport
@Serializable
sealed interface SseEvent {
    /** Unique identifier for this event instance */
    val eventId: SseEventId

    /** Server timestamp when event was created (milliseconds since epoch) */
    val timestampEventCreatedMillis: Long

    /** Event type discriminator (from SseEventTypes) */
    val eventType: String
}
