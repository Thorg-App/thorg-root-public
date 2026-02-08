package com.thorg.devCli.shellWrapped.postBuild.prodData

import com.asgard.core.file.File
import com.asgard.core.util.envDirectory
import com.asgardjvm.core.AsgardJson
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.util.extensions.readJson
import com.thorg.server.controller.thorg.data.EmptyAllPreviewsRequest
import com.thorg.thorg.serverInterface.data.reply.NotePreviewApiReply
import java.lang.System.exit

/**
 * Responsible for generating data that will be used in production, such as
 * generating metadata for doc note ids. */
suspend fun main(args: Array<String>) {
  val jsonFiles = JsonFiles()

  val requestedIds = jsonFiles.requestFile.readJson(Request::class.java)

  val mapAllNoteIdPreviewData = getAllNoteIdPreviewData()

  val mapDocRelatedData =
    requestedIds.requestedNoteIds.associateByTo(mutableMapOf(), { it }, {
      val preview = mapAllNoteIdPreviewData[it]!!
      DocRelatedNoteData(
        preview.title!!,
      )
    })

  jsonFiles.generatedFile.writeText(
    AsgardJson.toJson(Response(mapDocRelatedData)),
  )

  exit(0)
}

private suspend fun getAllNoteIdPreviewData(): Map<String, NotePreviewApiReply> {
  val response = DevCliFactory.getNotesClientFactory.previewGetClient().allPreviews(EmptyAllPreviewsRequest())

  val byId = response.previews.associateByTo(mutableMapOf(), { it.preview.id }, { it.preview })
  return byId
}

private class JsonFiles {
  val requestFile: File
  val generatedFile: File

  init {
    // $THORG_ROOT/source/app/thorg-vscode/thorg-core-shared-ts/data/note/doc/requested_doc_note_ids.json
    // $THORG_ROOT/source/app/thorg-vscode/thorg-core-shared-ts/data/note/doc/__generated_doc_note_data.json
    val docDirectory =
      envDirectory("THORG_VSCODE_ROOT")
        .resolveDirectory("thorg-core-shared-ts")
        .resolveDirectory("data")
        .resolveDirectory("note")
        .resolveDirectory("doc")

    requestFile = docDirectory.resolve("requested_doc_note_ids.json").verifyExists()
    generatedFile = docDirectory.resolve("__generated_doc_note_data.json").verifyExists()
  }
}

private data class Request(
  var requestedNoteIds: List<String>,
)

private data class Response(
  var map: Map<String, DocRelatedNoteData>,
)

private data class DocRelatedNoteData(
  val title: String,
)
