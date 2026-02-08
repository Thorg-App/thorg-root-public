package com.thorg.core.kernel.data.internalApi.vsc

/**
 * Result of processing a markdown editor change request.
 *
 * Sealed class to ensure exhaustive handling of all outcomes.
 */
sealed class MarkdownEditorChangeResult {
    /**
     * Change was processed successfully.
     *
     * File was written to disk and SSE event was emitted to the other editor.
     */
    data object Processed : MarkdownEditorChangeResult()

    /**
     * Change was dropped because it was detected as an echo.
     *
     * An echo is the same content we recently sent to the other editor,
     * now being sent back. This is normal behavior and not an error.
     */
    data object DroppedAsEcho : MarkdownEditorChangeResult()

    /**
     * Change was rejected due to validation failure.
     *
     * @param reason Human-readable description of why validation failed
     */
    data class ValidationError(val reason: String) : MarkdownEditorChangeResult()

    /**
     * Document has malformed frontmatter that could not be parsed.
     *
     * This can only occur for changes from the native editor, since the native
     * editor sends the raw document which may contain invalid YAML frontmatter.
     *
     * The WYSIWYG editor should display this error and disable editing until
     * the note is fixed in the native editor.
     *
     * @param reason Human-readable description of the YAML parsing error
     */
    data class Malformed(val reason: String) : MarkdownEditorChangeResult()

    /**
     * Document is missing frontmatter entirely.
     *
     * This can only occur for changes from the native editor, since the native
     * editor sends raw document content. Without frontmatter, we cannot identify
     * the note or support features like visit-history.
     *
     * The WYSIWYG editor should display a call-to-action for the user to add frontmatter.
     */
    data object FrontmatterNotPresent : MarkdownEditorChangeResult()

    /**
     * Document has frontmatter but is missing the required 'id' field (or 'id' is blank).
     *
     * This can only occur for changes from the native editor. Without a note ID,
     * we cannot support features like visit-history.
     *
     * The WYSIWYG editor should display a call-to-action for the user to add an id field.
     */
    data object FrontmatterMissingId : MarkdownEditorChangeResult()
}
