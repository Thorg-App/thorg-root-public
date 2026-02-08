package com.thorg.server.controller.vsc

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.vsc.WikiLinkResolverApiRequest
import com.thorg.serverInterface.data.response.vsc.WikiLinkResolverMetadataApiResponse
import com.thorg.serverInterface.data.response.vsc.WikiLinkResolverTransclusionApiResponse
import com.thorg.serverInterface.data.response.vsc.toMetadataApiResponse
import com.thorg.serverInterface.data.response.vsc.toTransclusionApiResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

/**
 * Controller for wiki link resolution in the WYSIWYG editor.
 *
 * Thin wrapper that routes requests to [WikiLinkResolverModel] via the kernel
 * and maps domain results to API response DTOs.
 */
@Controller(ThorgServerConstants.VSC.PerView.WikiLinkResolver.PATH)
class WikiLinkResolverController(
    private val thorgKernel: ThorgKernel,
    outFactory: OutFactory,
) {
    private val out: Out = outFactory.getOutForClass(WikiLinkResolverController::class)

    /** Resolve a wiki link target to note metadata. */
    @Post(ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.METADATA)
    suspend fun getMetadata(
        @Body request: WikiLinkResolverApiRequest,
    ): WikiLinkResolverMetadataApiResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.wikiLinkResolver
                .getMetadataForWikiLink(request.target, request.selectedNoteId)
                .toMetadataApiResponse()
        }

    /** Resolve a wiki link target to transclusion content. */
    @Post(ThorgServerConstants.VSC.PerView.WikiLinkResolver.Suffix.TRANSCLUSION_CONTENT)
    suspend fun getTransclusionContent(
        @Body request: WikiLinkResolverApiRequest,
    ): WikiLinkResolverTransclusionApiResponse =
        withRequestContext(out) {
            thorgKernel.api.vsc.wikiLinkResolver
                .getTransclusionContent(request.target, request.selectedNoteId)
                .toTransclusionApiResponse()
        }
}
