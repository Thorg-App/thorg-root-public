package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport

/**
 * Event type discriminator constants for SSE events.
 *
 * These constants are used in the `eventType` field of SSE events
 * to identify the type of event on the client side.
 */
@OmniExport
object SseEventTypes {
    const val NOTE_IN_FOCUS = "noteInFocus"
    const val ERROR = "error"

    /**
     * Signal that the SSE stream subscription is fully active and ready.
     * Emitted immediately when the Flux is subscribed, before any business events.
     * Clients can wait for this event to know events won't be lost.
     */
    const val CONNECTED = "connected"

    /**
     * Keep-alive heartbeat event.
     * Sent periodically to prevent connection timeouts from proxies/browsers.
     */
    const val HEARTBEAT = "heartbeat"

    /**
     * Integration test event.
     * Used by the SSE trigger endpoint to test event delivery without
     * depending on complex business logic.
     */
    const val SSE_INTEG_TEST_EVENT = "sseIntegTestEvent"

    /**
     * Markdown content changed event.
     * Emitted when markdown content changes and needs to be synchronized
     * between the native VSCode editor and the WYSIWYG webview editor.
     */
    const val MARKDOWN_CONTENT_CHANGED = "markdownContentChanged"

    /**
     * Native editor frontmatter issue event.
     * Emitted when native editor content has a frontmatter problem
     * (missing, malformed, or missing required 'id' field).
     * The WYSIWYG editor should block edits and show a call-to-action.
     */
    const val NATIVE_EDITOR_FRONTMATTER_ISSUE = "nativeEditorFrontmatterIssue"
}
