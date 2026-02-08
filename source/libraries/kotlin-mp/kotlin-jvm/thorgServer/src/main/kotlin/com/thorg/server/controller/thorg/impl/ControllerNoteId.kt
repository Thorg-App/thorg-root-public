package com.thorg.server.controller.thorg.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.NoteIdOperations
import com.thorg.server.controller.thorg.supporter.NoteFinder
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.reply.id.NoteIdApiReply
import com.thorg.serverInterface.data.reply.id.NoteIdNullableApiReply
import com.thorg.serverInterface.data.reply.id.NoteIdsApiReply
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.QueryValue

@Controller(ThorgServerConstants.UrlPath.Notes.Id.PATH)
class ControllerNoteId(
  private val thorgKernel: ThorgKernel,
  private val noteFinder: NoteFinder,
  outFactory: OutFactory,
) : NoteIdOperations {
  private val out: Out = outFactory.getOutForClass(ControllerNoteId::class)

  override suspend fun getIdByPath(
    @QueryValue notePath: String,
  ): NoteIdApiReply =
    withRequestContext(out) {
      out.info(
        "getting note ID by path",
        Val(notePath, ValType.FILE_PATH_STRING),
      )

      val note = this.noteFinder.findNoteByPathInWorkspaceOrNull(notePath)

      if (note == null) {
        throw NoSuchElementException("Note not found for path: $notePath")
      }

      NoteIdApiReply(id = note.id)
    }

  override suspend fun getIdByPathOrNull(
    @QueryValue notePath: String,
  ): NoteIdNullableApiReply =
    withRequestContext(out) {
      val note = this.noteFinder.findNoteByPathOrNull(notePath)

      if (note == null) {
        NoteIdNullableApiReply(id = null, reason = "Note not found for path: $notePath")
      } else {
        NoteIdNullableApiReply(id = note.id, reason = null)
      }
    }

  override suspend fun getAllIds(): NoteIdsApiReply =
    withRequestContext(out) {
      out.info("getting all note IDs")

      val allNotes = thorgKernel.workspace().notes()
      val ids = allNotes.map { it.id }

      out.info(
        "Found X note IDs",
        Val(ids.size, ValType.NUMBER_OF_NOTES),
      )

      NoteIdsApiReply(ids = ids)
    }
}
