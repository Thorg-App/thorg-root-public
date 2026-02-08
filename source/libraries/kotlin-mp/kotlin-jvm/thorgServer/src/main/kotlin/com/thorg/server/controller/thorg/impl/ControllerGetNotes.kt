package com.thorg.server.controller.thorg.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.thorg.api.GetNotesOperations
import com.thorg.server.controller.thorg.supporter.NoteFinder
import com.thorg.serverInterface.ThorgServerConstants
import com.thorg.serverInterface.data.request.ByExactNameApiRequest
import com.thorg.serverInterface.data.request.ByIdApiRequest
import com.thorg.serverInterface.data.request.ByPathApiRequest
import com.thorg.serverInterface.data.request.GetChildrenApiRequest
import com.thorg.serverInterface.data.request.GetDescendentsByIdApiRequest
import com.thorg.serverInterface.data.request.GetDescendentsWithEmbedsByIdApiRequest
import com.thorg.thorg.serverInterface.data.reply.NotesApiReply
import com.thorg.thorg.serverInterface.data.reply.toNotesResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller

@AnchorPoint("anchor_point.2VWfKsN84gFvz0VjVFPNwVZK")
@Controller(ThorgServerConstants.UrlPath.Notes.Get.PATH)
class ControllerGetNotes(
  private val thorgKernel: ThorgKernel,
  private val noteFinder: NoteFinder,
  outFactory: OutFactory,
) : GetNotesOperations {
  private val out: Out = outFactory.getOutForClass(ControllerGetNotes::class)

  override suspend fun all(): NotesApiReply =
    withRequestContext(out) {
      NotesApiReply.Companion.fromNotes(thorgKernel.workspace().notes())
    }

  override suspend fun byId(byIdApiRequest: ByIdApiRequest): NotesApiReply =
    withRequestContext(out) {
      NotesApiReply.Companion.fromOptionalNote(getNoteById(byIdApiRequest.id))
    }

  private suspend fun getNoteById(id: String): Note? = thorgKernel.workspace().noteIdIndex.getById(id)

  override suspend fun byExactName(
    @Body request: ByExactNameApiRequest,
  ): NotesApiReply =
    withRequestContext(out) {
      val notes = getNotesMatchingName(request.noteName)

      val response = NotesApiReply.Companion.fromNotes(notes)

      response
    }

  override suspend fun getChildren(
    @Body getChildrenApiRequest: GetChildrenApiRequest,
  ): NotesApiReply =
    withRequestContext(out) {
      getChildrenImpl(getChildrenApiRequest)
    }

  private suspend fun getChildrenImpl(getChildrenApiRequest: GetChildrenApiRequest): NotesApiReply {
    out.info(
      "getChildren for note name",
      Val(getChildrenApiRequest.noteName, ValType.NOTE_NAME),
    )

    val children =
      distinctChildrenOf(
        getNotesMatchingName(getChildrenApiRequest.noteName),
      )

    out.info(
      "Found X children for the note",
      Val(children.size, ValType.NUMBER_OF_NOTES),
    )

    return NotesApiReply.Companion.fromNotes(children)
  }

  override suspend fun getDescendentsById(request: GetDescendentsByIdApiRequest): NotesApiReply =
    withRequestContext(out) {
      thorgKernel
        .workspace()
        .traverser()
        .descendents(
          request.toDescendentsRequest(),
        ).descendentsDFS
        .toNotesResponse()
    }

  override suspend fun getDescendentsWithEmbedsById(request: GetDescendentsWithEmbedsByIdApiRequest): NotesApiReply =
    withRequestContext(out) {
      thorgKernel
        .workspace()
        .traverser()
        .descendentsWithEmbeds(
          request.id,
        ).toNotesResponse()
    }

  override suspend fun byPath(request: ByPathApiRequest): NotesApiReply =
    withRequestContext(out) {
      val notePath = request.notePath

      val note = this.noteFinder.findNoteByPathInWorkspaceOrNull(notePath)

      NotesApiReply.Companion.fromOptionalNote(
        note,
        request.toNameTruncationSize(),
      )
    }

  private suspend fun distinctChildrenOf(notesMatchingName: List<Note>): List<Note> =
    notesMatchingName
      .map {
        thorgKernel.workspace().noteNameIndex().childrenOf(it)
      }.flatten()
      .distinct()

  private suspend fun getNotesMatchingName(noteName: String): List<Note> {
    val notesMatchingName = thorgKernel.workspace().noteNameIndex().notesForName(noteName.lowercase())

    out.info(
      "Found X notes matching given name",
      Val(notesMatchingName.size, ValType.NUMBER_OF_NOTES),
      Val(noteName, ValType.NOTE_NAME),
    )
    return notesMatchingName
  }

  private suspend fun searchRequestProcessor() = thorgKernel.workspace().searchProcessor()
}
