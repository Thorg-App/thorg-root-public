package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * SSE event emitted when native editor content has a frontmatter issue.
 *
 * Sent to the WYSIWYG webview editor so it can:
 * 1. Block future edits (to avoid stale content divergence)
 * 2. Display a call-to-action for the user to fix the issue in the native editor
 */
@OmniExport
@Serializable
data class NativeEditorFrontmatterIssueSseEvent(
    override val eventId: SseEventId,
    override val timestampEventCreatedMillis: Long,
    /** Absolute path to the markdown file with the issue. */
    val filePath: String,
    /** The type of frontmatter issue detected. */
    val issueType: NativeEditorFrontmatterIssueType,
    /** Human-readable description of the issue. Only present for FRONTMATTER_MALFORMED. */
    val reason: String?,
    override val eventType: String = SseEventTypes.NATIVE_EDITOR_FRONTMATTER_ISSUE,
) : SseEvent
