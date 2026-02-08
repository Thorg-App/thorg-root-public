package com.thorg.server.controller.thorg.api

import com.thorg.server.controller.thorg.data.EmptyAllPreviewsRequest
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.LookupApiRequest
import com.thorg.serverInterface.data.request.SearchApiRequest
import com.thorg.thorg.serverInterface.data.reply.NotesPreviewApiReply
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

interface GetNotePreviewsOperations {
  @Post(
    uri = ThorgServerConstants.UrlPath.NotePreviews.Get.Suffix.ALL,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun allPreviews(
    @Body emptyRequest: EmptyAllPreviewsRequest,
  ): NotesPreviewApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.NotePreviews.Get.Suffix.BY_SEARCH,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun bySearch(
    @Body searchApiRequest: SearchApiRequest,
  ): NotesPreviewApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.NotePreviews.Get.Suffix.BY_LOOKUP,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun byLookup(
    @Body lookupApiRequest: LookupApiRequest,
  ): NotesPreviewApiReply
}
