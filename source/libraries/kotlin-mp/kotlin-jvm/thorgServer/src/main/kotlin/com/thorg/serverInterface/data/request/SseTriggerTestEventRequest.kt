package com.thorg.serverInterface.data.request

import com.thorg.core.shared.sse.SseStreamId
import io.micronaut.serde.annotation.Serdeable

/**
 * Request to trigger a test SSE event.
 *
 * @property streamId Which SSE stream to send the event to.
 * @property payload Payload to include in the test event.
 */
@Serdeable
data class SseTriggerTestEventRequest(
    val streamId: SseStreamId,
    val payload: String,
)
