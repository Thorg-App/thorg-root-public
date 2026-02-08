package com.thorg.serverInterface.data.request

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.serverInterface.data.request.addOn.NoteNameTruncationRequestAddOn
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Introspected
@Serdeable
data class ByPathApiRequest(
  val notePath: String,
  override val noteNameTruncationMaxLength: Int? = null,
) : NoteNameTruncationRequestAddOn,
  AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
