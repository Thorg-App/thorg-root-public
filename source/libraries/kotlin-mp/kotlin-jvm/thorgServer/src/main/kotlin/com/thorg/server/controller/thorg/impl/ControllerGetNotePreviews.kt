package com.thorg.server.controller.thorg.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.GetNotePreviewsOperations
import com.thorg.server.controller.thorg.data.EmptyAllPreviewsRequest
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.LookupApiRequest
import com.thorg.serverInterface.data.request.SearchApiRequest
import com.thorg.serverInterface.data.request.toPreviewConversionRequest
import com.thorg.thorg.serverInterface.data.reply.NotesPreviewApiReply
import com.thorg.thorg.serverInterface.data.reply.toNotePreviewReply
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller

@Controller(ThorgServerConstants.UrlPath.NotePreviews.Get.PATH)
class ControllerGetNotePreviews(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) : GetNotePreviewsOperations {
  private val out = outFactory.getOutForClass(ControllerGetNotePreviews::class)

  override suspend fun allPreviews(
    @Body emptyRequest: EmptyAllPreviewsRequest,
  ): NotesPreviewApiReply =
    withRequestContext(out) {
      NotesPreviewApiReply.fromNotes(thorgKernel.workspace().notes())
    }

  @AnchorPoint("anchor_point.dONRrMBgVFeS2TCGwuKIbwKr")
  override suspend fun bySearch(
    @Body searchApiRequest: SearchApiRequest,
  ): NotesPreviewApiReply =
    withRequestContext(out) {
      val searchReply =
        searchRequestProcessor()
          .search(searchApiRequest.toSimpleSearchRequest())

      val toNotePreviewReply =
        searchReply
          .noteBundle
          .toNotePreviewReply(
            previewConversionRequest = searchApiRequest.toPreviewConversionRequest(),
            noteCreationEligibility = searchReply.noteCreationEligibility,
          )

      toNotePreviewReply
    }

  override suspend fun byLookup(
    @Body lookupApiRequest: LookupApiRequest,
  ): NotesPreviewApiReply =
    withRequestContext(out) {
      val searchReply =
        searchRequestProcessor()
          .lookupIgnoreCase(lookupApiRequest.toUILookupRequest())

      searchReply.noteBundle.toNotePreviewReply(
        previewConversionRequest = lookupApiRequest.toPreviewConversionRequest(),
      )
    }

  private suspend fun searchRequestProcessor() = thorgKernel.workspace().searchProcessor()
}
