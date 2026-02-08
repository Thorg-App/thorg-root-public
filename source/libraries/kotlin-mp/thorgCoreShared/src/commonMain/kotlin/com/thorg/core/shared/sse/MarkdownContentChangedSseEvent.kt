package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event emitted when markdown content changes need to be pushed to clients.
 *
 * This event is broadcast to the appropriate editor (native or webview)
 * after a change is received from the other editor.
 */
@OmniExport
@Serializable
data class MarkdownContentChangedSseEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    /** Absolute path to the markdown file */
    val filePath: String,
    /** Complete markdown content (without frontmatter) */
    val markdown: String,
    /** Frontmatter as JSON string, or null if no frontmatter */
    val frontmatterJson: String?,
    override val eventType: String = SseEventTypes.MARKDOWN_CONTENT_CHANGED,
) : SseEvent
