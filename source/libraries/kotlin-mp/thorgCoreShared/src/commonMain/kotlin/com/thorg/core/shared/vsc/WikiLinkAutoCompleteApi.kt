package com.thorg.core.shared.vsc

import asgard.core.shared.annotation.OmniExport
import kotlinx.serialization.Serializable

/**
 * API request for wiki-link auto-completion.
 *
 * The client sends this when the user types in a wiki-link context
 * (e.g., after typing `[[` in a markdown editor).
 */
@OmniExport
@Serializable
data class WikiLinkAutoCompleteApiRequest(
    /** The search query string (can be empty for recently visited notes) */
    val query: String,
    /** Maximum number of results to return */
    val maxResults: Int = 20,
)

/**
 * API response for wiki-link auto-completion.
 *
 * Contains a list of note suggestions that match the query.
 */
@OmniExport
@Serializable
data class WikiLinkAutoCompleteApiResponse(
    /** Completion suggestions ordered by relevance */
    val items: List<WikiLinkCompletionItem>,
)

/**
 * A single wiki-link auto-completion suggestion.
 */
@OmniExport
@Serializable
data class WikiLinkCompletionItem(
    /** Note name (original case) */
    val noteName: String,
    /** Unique note identifier */
    val noteId: String,
    /** Note title (from frontmatter) */
    val noteTitle: String,
    /** Name of the vault containing this note */
    val vaultName: String,
    /** Absolute path to the vault directory */
    val vaultPath: String,
)
