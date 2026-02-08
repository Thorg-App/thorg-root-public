package com.thorg.core.kernel.impl.internalApi.vsc

import com.thorg.core.kernel.internalApi.vsc.WikiLinkAutoCompleteModel
import com.thorg.core.search.autocomplete.AutoCompletionSearcher
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse
import com.thorg.core.shared.vsc.WikiLinkCompletionItem

/**
 * Implementation of [WikiLinkAutoCompleteModel].
 *
 * Thin adapter that converts between API types and search infrastructure types.
 */
class WikiLinkAutoCompleteModelImpl(
    private val autoCompletionSearcher: AutoCompletionSearcher,
) : WikiLinkAutoCompleteModel {

    override suspend fun getAutoCompleteSuggestions(
        request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse {
        val result = autoCompletionSearcher.search(
            query = request.query,
            maxResults = request.maxResults,
        )
        return WikiLinkAutoCompleteApiResponse(
            items = result.items.map { item ->
                WikiLinkCompletionItem(
                    noteName = item.noteName,
                    noteId = item.noteId,
                    noteTitle = item.noteTitle,
                    vaultName = item.vaultName,
                    vaultPath = item.vaultPath,
                )
            }
        )
    }
}
