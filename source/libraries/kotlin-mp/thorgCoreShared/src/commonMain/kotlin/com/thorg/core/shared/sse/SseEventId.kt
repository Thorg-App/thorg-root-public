package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * Structured identifier for SSE events.
 *
 * Format: `{serverStartTimeMillis}:{streamName}:{sequenceNum}`
 *
 * Properties:
 * - serverStartTimeMillis: Ensures uniqueness across server restarts
 * - streamName: Enables per-stream ordering without ID clashes
 * - sequenceNum: Monotonic within stream, enables Last-Event-ID replay
 */
@OmniExport
@Serializable
data class SseEventId(
    val serverStartTimeMillis: Long,
    val streamName: String,
    val sequenceNum: Long,
) {
    override fun toString(): String = "$serverStartTimeMillis:$streamName:$sequenceNum"
}
