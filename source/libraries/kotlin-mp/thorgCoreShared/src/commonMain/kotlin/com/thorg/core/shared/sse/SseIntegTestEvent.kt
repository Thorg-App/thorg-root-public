package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event for integration testing.
 *
 * Carries an arbitrary payload string that tests can set and verify.
 * Used by the SSE trigger endpoint to test event delivery without
 * depending on complex business logic.
 */
@OmniExport
@Serializable
data class SseIntegTestEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    /** Arbitrary test payload string. */
    val payload: String,
    override val eventType: String = SseEventTypes.SSE_INTEG_TEST_EVENT,
) : SseEvent
