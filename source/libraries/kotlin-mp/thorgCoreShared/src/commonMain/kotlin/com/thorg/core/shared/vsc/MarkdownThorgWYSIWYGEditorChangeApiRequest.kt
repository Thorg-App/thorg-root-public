package com.thorg.core.shared.vsc

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * API request for markdown changes from the Thorg WYSIWYG webview editor.
 *
 * The WYSIWYG editor sends pre-split content: markdown body (without frontmatter)
 * and frontmatter as a separate JSON string.
 *
 * Unlike [MarkdownNativeEditorChangeApiRequest], this request contains already-parsed
 * content because the WYSIWYG editor works with structured document components.
 */
@OmniExport
@Serializable
data class MarkdownThorgWYSIWYGEditorChangeApiRequest(
    /** Absolute path to the markdown file */
    val filePath: String,
    /** Markdown content without frontmatter */
    val markdown: String,
    /** Frontmatter as JSON string, or null if no frontmatter */
    val frontmatterJson: String?,
    /** Client timestamp when the change was made (milliseconds since epoch) */
    val timestampMillis: Long,
)
