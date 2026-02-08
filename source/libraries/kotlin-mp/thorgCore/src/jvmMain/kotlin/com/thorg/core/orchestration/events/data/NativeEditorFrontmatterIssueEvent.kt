package com.thorg.core.orchestration.events.data

import com.thorg.core.orchestration.events.EventType
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueType
import kotlinx.serialization.Serializable

/**
 * Internal event emitted when native editor content has a frontmatter issue.
 *
 * This event is translated to [com.thorg.core.shared.sse.NativeEditorFrontmatterIssueSseEvent]
 * and broadcast to the WYSIWYG webview editor via SSE.
 */
@Serializable
class NativeEditorFrontmatterIssueEvent(
    /** Absolute path to the markdown file with the issue. */
    val filePath: String,
    /** The type of frontmatter issue detected. */
    val issueType: NativeEditorFrontmatterIssueType,
    /** Human-readable description of the issue. Only present for FRONTMATTER_MALFORMED. */
    val reason: String?,
) : Event(EventType.NativeEditorFrontmatterIssue)
