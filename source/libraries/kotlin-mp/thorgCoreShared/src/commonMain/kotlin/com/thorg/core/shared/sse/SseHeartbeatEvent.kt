package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * Keep-alive heartbeat event for SSE streams.
 *
 * Sent periodically to prevent connection timeouts from proxies and browsers.
 * Clients can safely ignore these events.
 */
@OmniExport
@Serializable
data class SseHeartbeatEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    override val eventType: String = SseEventTypes.HEARTBEAT,
) : SseEvent
