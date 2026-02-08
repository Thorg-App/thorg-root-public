package com.thorg.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonInclude
import com.thorg.core.data.core.Note
import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.thorg.serverInterface.data.value.NameTruncationSize
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class NotesApiReply(
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val notes: List<MatchedNoteApiReply>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    fun fromNotes(notes: List<Note>): NotesApiReply = NotesApiReply(notes.map { n -> MatchedNoteApiReply.from(n) })

    fun fromOptionalNote(
      note: Note?,
      nameTruncationSize: NameTruncationSize? = null,
    ): NotesApiReply {
      val notes =
        note?.let {
          listOf(
            MatchedNoteApiReply.from(
              note = it,
              nameTruncationSize = nameTruncationSize,
            ),
          )
        } ?: emptyList()

      return NotesApiReply(notes)
    }

    fun fromNoteBundle(noteBundle: FoundNoteBundle): NotesApiReply =
      NotesApiReply(noteBundle.searchResults.map { r -> MatchedNoteApiReply.from(r.note, r.score) })
  }
}

fun FoundNoteBundle.toNotesResponse(): NotesApiReply = NotesApiReply.fromNoteBundle(this)

fun List<Note>.toNotesResponse(): NotesApiReply = NotesApiReply.fromNotes(this)
