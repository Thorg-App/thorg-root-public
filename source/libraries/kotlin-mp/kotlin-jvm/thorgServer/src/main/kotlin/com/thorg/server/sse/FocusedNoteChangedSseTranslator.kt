package com.thorg.server.sse

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.FocusActionOrigin
import com.thorg.core.orchestration.events.data.FocusedNoteChangedEvent
import com.thorg.core.shared.sse.NoteInFocusSseEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId
import jakarta.inject.Singleton

/**
 * Translates [FocusedNoteChangedEvent] to [NoteInFocusSseEvent] for SSE broadcast.
 *
 * Routes events to the "other" view based on origin:
 * - Events from [FocusActionOrigin.ThorgMainWebview] → broadcast to [SseStreamId.ThorgExtHost]
 * - Events from [FocusActionOrigin.VSCodeHostEditor] → broadcast to [SseStreamId.ThorgMainWebview]
 *
 * This prevents echo: the view that initiated the focus change doesn't receive the event back.
 */
@Singleton
class FocusedNoteChangedSseTranslator : SseEventTranslator<FocusedNoteChangedEvent> {
    override val eventType: EventType = EventType.FocusedNoteChanged

    override fun targetStreamsFor(event: FocusedNoteChangedEvent): Set<SseStreamId> {
        return when (event.origin) {
            FocusActionOrigin.ThorgMainWebview -> setOf(SseStreamId.ThorgExtHost)
            FocusActionOrigin.VSCodeHostEditor -> setOf(SseStreamId.ThorgMainWebview)
        }
    }

    override fun translate(
        event: FocusedNoteChangedEvent,
        streamId: SseStreamId,
        eventIdFactory: SseEventIdFactory,
    ): SseEvent {
        return NoteInFocusSseEvent(
            eventId = eventIdFactory.nextId(streamId),
            timestampEventCreatedMillis = System.currentTimeMillis(),
            noteId = event.newNoteId,
            previousNoteId = event.previousNoteId,
        )
    }
}
