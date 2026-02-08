package com.thorg.server.sse

import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.MarkdownContentChangedEvent
import com.thorg.core.shared.sse.MarkdownContentChangedSseEvent
import com.thorg.core.shared.sse.SseEvent
import com.thorg.core.shared.sse.SseStreamId
import jakarta.inject.Singleton

/**
 * Translates [MarkdownContentChangedEvent] to [MarkdownContentChangedSseEvent] for SSE broadcast.
 *
 * Routes events to the "other" editor based on origin:
 * - Events from [MarkdownChangeOrigin.NativeEditor] -> broadcast to [SseStreamId.ThorgMainWebview] (webview)
 * - Events from [MarkdownChangeOrigin.WebviewEditor] -> broadcast to [SseStreamId.ThorgExtHost] (native editor)
 *
 * Note: Event emission is controlled at [com.thorg.core.kernel.impl.internalApi.vsc.ThorgMarkdownEditorModelImpl]
 * based on [com.thorg.core.kernel.config.MarkdownEditorConfig.emitEventsFromWebviewToNative].
 * By default, WebviewEditor events are NOT emitted at the source (VSCode file-watching handles this).
 *
 * @AnchorPoint("anchor_point.svTGF5HPz0sSPgltMZYqCjKP.E")
 */
@Singleton
class MarkdownContentChangedSseTranslator : SseEventTranslator<MarkdownContentChangedEvent> {

    override val eventType: EventType = EventType.MarkdownContentChanged

    override fun targetStreamsFor(event: MarkdownContentChangedEvent): Set<SseStreamId> {
        return when (event.origin) {
            MarkdownChangeOrigin.NativeEditor -> setOf(SseStreamId.ThorgMainWebview)
            MarkdownChangeOrigin.WebviewEditor -> setOf(SseStreamId.ThorgExtHost)
        }
    }

    override fun translate(
        event: MarkdownContentChangedEvent,
        streamId: SseStreamId,
        eventIdFactory: SseEventIdFactory,
    ): SseEvent {
        return MarkdownContentChangedSseEvent(
            eventId = eventIdFactory.nextId(streamId),
            timestampEventCreatedMillis = System.currentTimeMillis(),
            filePath = event.filePath,
            markdown = event.markdown,
            frontmatterJson = event.frontmatterJson,
        )
    }
}
