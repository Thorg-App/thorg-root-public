package com.thorg.core.kernel.internalApi.vsc

/**
 * Internal API for VSCode-related operations.
 *
 * This is a container interface following the architecture's VSCModel structure,
 * organizing VSCode-specific functionality into a cohesive sub-API.
 */
interface VSCInternalAPI {
    /**
     * Handles markdown synchronization between native VSCode editor and WYSIWYG webview
     * for the currently active markdown document.
     *
     * Owns echo detection for BOTH directions (native editor and webview).
     * Uses shared echo cache to prevent infinite update loops.
     */
    val activeMarkdownEditor: ThorgMarkdownEditorModel

    /**
     * Provides wiki-link auto-completion suggestions for the markdown editor.
     *
     * Searches across note names and content with relevance-based ranking.
     */
    val wikiLinkAutoComplete: WikiLinkAutoCompleteModel

    /**
     * Resolves wiki links to note metadata and transclusion content.
     *
     * Used by the WYSIWYG editor to resolve `[[target]]` links against
     * indexed notes via [NoteNameIndex].
     */
    val wikiLinkResolver: WikiLinkResolverModel
}
