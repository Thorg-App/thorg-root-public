package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.ByExactNameApiRequest
import com.thorg.serverInterface.data.request.ByIdApiRequest
import com.thorg.serverInterface.data.request.ByPathApiRequest
import com.thorg.serverInterface.data.request.GetChildrenApiRequest
import com.thorg.serverInterface.data.request.GetDescendentsByIdApiRequest
import com.thorg.serverInterface.data.request.GetDescendentsWithEmbedsByIdApiRequest
import com.thorg.thorg.serverInterface.data.reply.NotesApiReply
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

/**
 * Defines the common operations for getting notes via the Thorg API.
 * Both the server controller and the HTTP client can implement/extend this contract.
 */
interface GetNotesOperations {
  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.ALL,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun all(): NotesApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.BY_ID,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun byId(
    @Body byIdApiRequest: ByIdApiRequest,
  ): NotesApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.BY_EXACT_NAME,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun byExactName(
    @Body request: ByExactNameApiRequest,
  ): NotesApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.CHILDREN_BY_EXACT_NAME,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getChildren(
    @Body getChildrenApiRequest: GetChildrenApiRequest,
  ): NotesApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.DESCENDENTS_BY_ID,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getDescendentsById(
    @Body request: GetDescendentsByIdApiRequest,
  ): NotesApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.DESCENDENTS_WITH_EMBEDS_BY_ID,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getDescendentsWithEmbedsById(
    @Body request: GetDescendentsWithEmbedsByIdApiRequest,
  ): NotesApiReply

  @Post(
    uri = ThorgServerConstants.UrlPath.Notes.Get.Suffix.BY_PATH,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun byPath(
    @Body request: ByPathApiRequest,
  ): NotesApiReply
}
