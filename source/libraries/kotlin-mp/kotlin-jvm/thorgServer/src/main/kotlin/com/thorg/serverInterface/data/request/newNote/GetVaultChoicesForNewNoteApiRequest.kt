package com.thorg.serverInterface.data.request.newNote

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.kernel.data.internalApi.note.creation.GetSortedVaultsForNoteCreationRequest
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class GetVaultChoicesForNewNoteApiRequest(
  val noteName: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toInternal(): GetSortedVaultsForNoteCreationRequest =
    GetSortedVaultsForNoteCreationRequest(
      noteName = this.noteName,
    )
}
