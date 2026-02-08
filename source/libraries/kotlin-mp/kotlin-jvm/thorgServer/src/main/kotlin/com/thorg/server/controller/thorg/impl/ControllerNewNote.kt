package com.thorg.server.controller.thorg.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.NewNoteOperations
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.newNote.CreateNoteApiRequest
import com.thorg.serverInterface.data.request.newNote.GetVaultChoicesForNewNoteApiRequest
import com.thorg.serverInterface.data.response.newNote.CreateNoteApiReply
import com.thorg.serverInterface.data.response.newNote.VaultChoicesApiReply
import com.thorg.serverInterface.data.response.vault.toVaultApiRepply
import io.micronaut.http.annotation.Controller

@Controller(ThorgServerConstants.UrlPath.NoteCreation.PATH)
class ControllerNewNote(
  private val thorgKernel: ThorgKernel,
  private val outFactory: OutFactory,
) : NewNoteOperations {
  private val out: Out = outFactory.getOutForClass(ControllerNewNote::class)

  /**
   * [getVaultChoicesForNoteCreation](thorg://notes/3ak6qe14ku47jnl6dn3q743)
   *  */
  @AnchorPoint("anchor_point.vhSMRcffWUqcW3Zn6g7GK4qo.E")
  override suspend fun getVaultChoicesForNoteCreation(request: GetVaultChoicesForNewNoteApiRequest): VaultChoicesApiReply =
    withRequestContext(out) {
      VaultChoicesApiReply(
        thorgKernel.api.note.creation
          .getSortedVaultForCreation(
            request.toInternal(),
          ).toVaultApiRepply(),
      )
    }

  /**
   * [createNewNote](thorg://notes/7wyot0oolbqf9mx15li77r5)
   *
   * Creates a new note in the specified vault.
   */
  @AnchorPoint("anchor_point.Ysf5atqgWH00m165CZDCgLBS.E")
  override suspend fun createNewNote(request: CreateNoteApiRequest): CreateNoteApiReply =
    withRequestContext(out) {
      val note =
        thorgKernel.api.note.creation
          .createNote(
            request.toInternal(),
          )
      CreateNoteApiReply.from(note)
    }
}
