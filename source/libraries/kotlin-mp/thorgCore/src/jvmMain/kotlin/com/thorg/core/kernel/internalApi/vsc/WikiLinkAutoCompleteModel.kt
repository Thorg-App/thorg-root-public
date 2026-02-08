package com.thorg.core.kernel.internalApi.vsc

import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse

/**
 * Model for wiki-link auto-completion suggestions.
 *
 * Provides note suggestions as the user types wiki-links (e.g., after `[[`).
 * Delegates to the search infrastructure for actual query execution.
 */
interface WikiLinkAutoCompleteModel {
    /**
     * Get wiki-link auto-completion suggestions based on a query.
     *
     * Searches across note names and content with relevance-based ranking.
     * For empty queries, returns recently visited notes.
     *
     * @param request The auto-completion request containing the search query.
     * @return Response containing matching note suggestions.
     */
    suspend fun getAutoCompleteSuggestions(
        request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse
}
