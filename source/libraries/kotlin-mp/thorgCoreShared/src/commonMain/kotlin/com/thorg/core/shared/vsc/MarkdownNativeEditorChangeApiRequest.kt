package com.thorg.core.shared.vsc

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * API request for markdown changes from the native VSCode text editor.
 *
 * The native editor sends the complete document content (including frontmatter if any).
 * The server is responsible for parsing the document to extract frontmatter and markdown body.
 *
 * Unlike [MarkdownThorgWYSIWYGEditorChangeApiRequest], this request sends raw document content
 * because the native editor has no knowledge of Thorg's frontmatter structure.
 */
@OmniExport
@Serializable
data class MarkdownNativeEditorChangeApiRequest(
    /** Absolute path to the markdown file */
    val filePath: String,
    /** Complete document content including frontmatter (if any) */
    val fullDocument: String,
    /** Client timestamp when the change was made (milliseconds since epoch) */
    val timestampMillis: Long,
)
