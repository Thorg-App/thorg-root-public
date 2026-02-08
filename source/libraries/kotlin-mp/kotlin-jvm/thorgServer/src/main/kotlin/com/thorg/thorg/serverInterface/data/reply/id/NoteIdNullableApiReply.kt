package com.thorg.serverInterface.data.reply.id

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class NoteIdNullableApiReply(
  @JsonProperty("id")
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val id: String?,
  @JsonProperty("reason")
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val reason: String?,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
