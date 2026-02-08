package com.thorg.server.sse

import com.thorg.core.shared.sse.NoteInFocusSseEvent
import com.thorg.core.shared.sse.SseEventId

/**
 * Test factory for creating SSE test fixtures.
 *
 * Provides consistent test event creation across SSE test classes.
 */
object SseTestFactory {

    /** Default server start time for test events (fixed for deterministic tests). */
    const val DEFAULT_SERVER_START_TIME_MILLIS = 1705555200000L

    /**
     * Creates a NoteInFocusSseEvent for testing.
     *
     * @param seqNum Sequence number for the event ID
     * @param noteId The focused note ID
     * @param previousNoteId The previously focused note ID (nullable)
     * @param streamName Stream name for event ID (defaults to "test")
     */
    fun createNoteInFocusEvent(
        seqNum: Long,
        noteId: String,
        previousNoteId: String?,
        streamName: String = "test",
    ): NoteInFocusSseEvent {
        return NoteInFocusSseEvent(
            eventId = SseEventId(
                serverStartTimeMillis = DEFAULT_SERVER_START_TIME_MILLIS,
                streamName = streamName,
                sequenceNum = seqNum,
            ),
            timestampEventCreatedMillis = System.currentTimeMillis(),
            noteId = noteId,
            previousNoteId = previousNoteId,
        )
    }
}
