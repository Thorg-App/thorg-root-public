package com.thorg.server.controller.vsc

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiRequest
import com.thorg.core.shared.vsc.WikiLinkAutoCompleteApiResponse
import com.thorg.server.context.withRequestContext
import com.thorg.serverInterface.ThorgServerConstants
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

/**
 * Controller for wiki-link auto-completion in markdown editors.
 *
 * Provides suggestions for wiki-links as the user types, searching across
 * note names and content with relevance-based ranking.
 */
@Controller(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.PATH)
class MarkdownEditorAutoCompleteController(
    private val thorgKernel: ThorgKernel,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(MarkdownEditorAutoCompleteController::class)

    /** Get wiki-link auto-completion suggestions. */
    @Post(ThorgServerConstants.VSC.PerView.ActiveMarkdownEditor.Suffix.AUTO_COMPLETE)
    suspend fun getAutoCompleteSuggestions(
        @Body request: WikiLinkAutoCompleteApiRequest,
    ): WikiLinkAutoCompleteApiResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.wikiLinkAutoComplete.getAutoCompleteSuggestions(request)
        }
}
