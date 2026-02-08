package com.thorg.server.controller.thorg.api

import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.reply.id.NoteIdApiReply
import com.thorg.serverInterface.data.reply.id.NoteIdNullableApiReply
import com.thorg.serverInterface.data.reply.id.NoteIdsApiReply
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.QueryValue

/**
 * Defines the operations for note ID API.
 * Both the server controller and the HTTP client can implement/extend this contract.
 */
interface NoteIdOperations {
  @Get(
    uri = ThorgServerConstants.UrlPath.Notes.Id.Suffix.BY_PATH,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getIdByPath(
    @QueryValue notePath: String,
  ): NoteIdApiReply

  @Get(
    uri = ThorgServerConstants.UrlPath.Notes.Id.Suffix.BY_PATH_OR_NULL,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getIdByPathOrNull(
    @QueryValue notePath: String,
  ): NoteIdNullableApiReply

  @Get(
    uri = ThorgServerConstants.UrlPath.Notes.Id.Suffix.ALL,
    produces = [MediaType.APPLICATION_JSON],
  )
  suspend fun getAllIds(): NoteIdsApiReply
}
