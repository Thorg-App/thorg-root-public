package com.thorg.serverInterface.data.response.newNote

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Note
import com.thorg.thorg.serverInterface.data.reply.NoteApiReply
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API response for note creation.
 *
 * @param note The newly created note
 */
@Serializable
@Serdeable
@AnchorPoint("anchor_point.CreateNoteApiReply.main")
data class CreateNoteApiReply(
  val note: NoteApiReply,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun from(note: Note): CreateNoteApiReply =
      CreateNoteApiReply(
        note = NoteApiReply.from(note),
      )
  }
}
