package com.thorg.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonInclude
import com.thorg.core.data.core.Note
import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.core.kernel.logic.noteCreation.NoteCreationEligibilityApiReply
import com.thorg.thorg.serverInterface.data.value.NameTruncationSize
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/** Contains [NotesPreviewApiReply] */
@Serializable
@Serdeable
data class NotesPreviewApiReply(
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val previews: List<MatchedPreviewNoteApiReply>,
  val noteCreationEligibility: NoteCreationEligibilityApiReply? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    suspend fun fromNotes(
      notes: List<Note>,
      previewConversionRequest: PreviewConversionRequest = PreviewConversionRequest.DEFAULT,
    ): NotesPreviewApiReply =
      NotesPreviewApiReply(
        notes.map { note ->
          MatchedPreviewNoteApiReply.from(
            note,
            previewConversionRequest = previewConversionRequest,
          )
        },
      )

    suspend fun fromNoteBundle(
      noteBundle: FoundNoteBundle,
      previewConversionRequest: PreviewConversionRequest,
      noteCreationEligibility: NoteCreationEligibilityApiReply? = null,
    ): NotesPreviewApiReply {
      val previews =
        noteBundle.searchResults.map { r ->
          MatchedPreviewNoteApiReply.from(
            r.note,
            r.score,
            previewConversionRequest,
          )
        }

      return NotesPreviewApiReply(
        previews,
        noteCreationEligibility,
      )
    }
  }
}

suspend fun FoundNoteBundle.toNotePreviewReply(
  previewConversionRequest: PreviewConversionRequest,
  noteCreationEligibility: NoteCreationEligibilityApiReply? = null,
): NotesPreviewApiReply =
  NotesPreviewApiReply.fromNoteBundle(
    this,
    previewConversionRequest,
    noteCreationEligibility = noteCreationEligibility,
  )

suspend fun List<Note>.toNotePreviewReply(): NotesPreviewApiReply = NotesPreviewApiReply.fromNotes(this)

@Serializable
data class PreviewConversionRequest(
  val lengthForNoteNameTruncation: NameTruncationSize? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    val DEFAULT = PreviewConversionRequest()
  }
}
