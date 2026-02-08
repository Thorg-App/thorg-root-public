package com.thorg.core.shared.sse

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * Discriminator for different types of frontmatter issues detected in native editor content.
 *
 * Used by WYSIWYG editor to display appropriate call-to-action messages.
 */
@OmniExport
@Serializable
enum class NativeEditorFrontmatterIssueType {
    /** Document has no frontmatter block at all. */
    FRONTMATTER_NOT_PRESENT,

    /** Document has frontmatter but is missing required 'id' field (or 'id' is blank). */
    FRONTMATTER_MISSING_ID,

    /** Document has malformed YAML frontmatter that could not be parsed. */
    FRONTMATTER_MALFORMED,
}
