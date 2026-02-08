package com.thorg.core.kernel.internalApi.vsc

/**
 * Domain result for wiki link metadata resolution.
 *
 * Contains note identity and location information needed
 * by the WYSIWYG editor to navigate to the linked note.
 */
data class WikiLinkResolvedNote(
    val title: String,
    val id: String,
    val vaultName: String,
    val path: String,
)

/**
 * Domain result for wiki link transclusion content resolution.
 *
 * Composes [WikiLinkResolvedNote] (note identity/location metadata) with the raw
 * markdown content needed for inline transclusion rendering in the WYSIWYG editor.
 */
data class WikiLinkResolvedTransclusion(
    val note: WikiLinkResolvedNote,
    val rawMarkdownWithoutFrontmatter: String,
)

/**
 * Model for resolving wiki links to note metadata and transclusion content.
 *
 * Resolves `[[target]]` wiki links by looking up notes by name via the
 * note name index. Supports optional disambiguation via `selectedNoteId`.
 */
interface WikiLinkResolverModel {

    /**
     * Resolve a wiki link target to note metadata.
     *
     * @param target The wiki link target name (e.g., "my-note").
     * @param selectedNoteId When provided, filters results to only the note with this ID.
     * @return Matching notes with their metadata. Empty list when no notes match.
     */
    suspend fun getMetadataForWikiLink(
        target: String,
        selectedNoteId: String?,
    ): List<WikiLinkResolvedNote>

    /**
     * Resolve a wiki link target to transclusion content.
     *
     * @param target The wiki link target name (e.g., "my-note").
     * @param selectedNoteId When provided, filters results to only the note with this ID.
     * @return Matching notes with metadata and raw markdown content. Empty list when no notes match.
     */
    suspend fun getTransclusionContent(
        target: String,
        selectedNoteId: String?,
    ): List<WikiLinkResolvedTransclusion>
}
