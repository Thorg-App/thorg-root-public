package com.thorg.server.sse

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.NativeEditorFrontmatterIssueEvent
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueSseEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId
import jakarta.inject.Singleton

/**
 * Translates [NativeEditorFrontmatterIssueEvent] to [NativeEditorFrontmatterIssueSseEvent] for SSE broadcast.
 *
 * Routes events to [SseStreamId.ThorgMainWebview] so the WYSIWYG editor can:
 * 1. Block future edits to avoid stale content divergence
 * 2. Display a call-to-action for the user to fix the frontmatter issue
 */
@Singleton
class NativeEditorFrontmatterIssueSseTranslator : SseEventTranslator<NativeEditorFrontmatterIssueEvent> {

    override val eventType: EventType = EventType.NativeEditorFrontmatterIssue

    override fun targetStreamsFor(event: NativeEditorFrontmatterIssueEvent): Set<SseStreamId> {
        // Always send to webview - these events originate from native editor
        return setOf(SseStreamId.ThorgMainWebview)
    }

    override fun translate(
        event: NativeEditorFrontmatterIssueEvent,
        streamId: SseStreamId,
        eventIdFactory: SseEventIdFactory,
    ): SseEvent {
        return NativeEditorFrontmatterIssueSseEvent(
            eventId = eventIdFactory.nextId(streamId),
            timestampEventCreatedMillis = System.currentTimeMillis(),
            filePath = event.filePath,
            issueType = event.issueType,
            reason = event.reason,
        )
    }
}
