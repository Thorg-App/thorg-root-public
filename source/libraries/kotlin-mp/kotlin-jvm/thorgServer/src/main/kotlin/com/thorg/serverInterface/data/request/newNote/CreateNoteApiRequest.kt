package com.thorg.serverInterface.data.request.newNote

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.file
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.kernel.data.internalApi.note.creation.CreateNoteRequest
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API request to create a new note.
 *
 * @param noteName Note name without .md extension
 * @param vaultPath Absolute path to the vault where the note should be created
 */
@Serializable
@Serdeable
@AnchorPoint("anchor_point.CreateNoteApiRequest.main")
data class CreateNoteApiRequest(
  val noteName: String,
  val vaultPath: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toInternal(): CreateNoteRequest =
    CreateNoteRequest(
      noteName = this.noteName,
      vaultPath = file(this.vaultPath).path,
    )
}
