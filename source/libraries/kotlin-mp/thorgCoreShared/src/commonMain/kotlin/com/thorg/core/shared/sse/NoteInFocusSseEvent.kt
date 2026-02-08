package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event emitted when the focused note changes.
 */
@OmniExport
@Serializable
data class NoteInFocusSseEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    /** The ID of the newly focused note */
    val noteId: String,
    /** The ID of the previously focused note, or null if none */
    val previousNoteId: String?,
    override val eventType: String = SseEventTypes.NOTE_IN_FOCUS,
) : SseEvent
