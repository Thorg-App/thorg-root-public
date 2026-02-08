package com.thorg.thorg.serverInterface.data.reply.graph

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.graph.apiPrep.data.NoteInGraphPreview
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API reply representation of note preview for graph visualization.
 */
@Serializable
@Serdeable
data class NoteInGraphPreviewReply(
  val id: String,
  val title: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun fromNoteInGraphPreview(preview: NoteInGraphPreview): NoteInGraphPreviewReply =
      NoteInGraphPreviewReply(
        id = preview.id,
        title = preview.title,
      )
  }
}
