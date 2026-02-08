package com.thorg.server.controller.thorg.api

import com.asgard.core.annotation.AnchorPoint
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.newNote.CreateNoteApiRequest
import com.thorg.serverInterface.data.request.newNote.GetVaultChoicesForNewNoteApiRequest
import com.thorg.serverInterface.data.response.newNote.CreateNoteApiReply
import com.thorg.serverInterface.data.response.newNote.VaultChoicesApiReply
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Post

/**
 * [NewNoteOperations](thorg://notes/awf833gpe273vyaxm51yp8d)
 *
 * Operations for creating new notes.
 */
@AnchorPoint("anchor_point.HfB9jlcxEThkMowMjGTliR3M.E")
interface NewNoteOperations {
  /**
   * [getVaultChoicesForNoteCreation](thorg://notes/3ak6qe14ku47jnl6dn3q743)
   * */
  @Post(
    uri = ThorgServerConstants.UrlPath.NoteCreation.Suffix.VAULT_CHOICES,
    produces = [MediaType.APPLICATION_JSON],
  )
  @AnchorPoint("anchor_point.8WbRG0FrLFJoVGWzEvVXz6n0.E")
  suspend fun getVaultChoicesForNoteCreation(
    @Body request: GetVaultChoicesForNewNoteApiRequest,
  ): VaultChoicesApiReply

  /**
   * [createNewNote](thorg://notes/7wyot0oolbqf9mx15li77r5)
   *
   * Creates a new note in the specified vault.
   */
  @Post(
    uri = ThorgServerConstants.UrlPath.NoteCreation.Suffix.CREATE_NOTE,
    produces = [MediaType.APPLICATION_JSON],
  )
  @AnchorPoint("anchor_point.wtbEZTJpDSb5SMZaKakoqI74.E")
  suspend fun createNewNote(
    @Body request: CreateNoteApiRequest,
  ): CreateNoteApiReply
}
