package com.thorg.core.orchestration.events.data

import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * Emitted when markdown content changes need to be synchronized between editors.
 *
 * This event is emitted after a markdown change is written to disk, allowing
 * the SSE layer to broadcast the change to the appropriate editor
 * (native or webview, depending on origin).
 */
@Serializable
class MarkdownContentChangedEvent(
    /** Absolute path to the markdown file */
    val filePath: String,
    /** Complete markdown content (without frontmatter) */
    val markdown: String,
    /** Frontmatter as JSON string, or null if no frontmatter */
    val frontmatterJson: String?,
    /** Origin of the change - determines which editor receives the SSE notification */
    val origin: MarkdownChangeOrigin,
) : Event(EventType.MarkdownContentChanged)
