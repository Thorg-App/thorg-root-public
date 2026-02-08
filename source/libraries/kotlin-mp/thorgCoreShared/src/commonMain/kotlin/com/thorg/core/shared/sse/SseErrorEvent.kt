package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event indicating an error occurred during stream processing.
 *
 * Sent when an error occurs after HTTP 200 has been sent (in-stream phase).
 * Pre-stream errors use GlobalExceptionHandler and return HTTP error codes.
 */
@OmniExport
@Serializable
data class SseErrorEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    /** Error code for programmatic handling (e.g., "stream_error", "broadcast_failed") */
    val code: String,
    /** Human-readable error message (not sensitive - no stack traces) */
    val message: String,
    override val eventType: String = SseEventTypes.ERROR,
) : SseEvent
