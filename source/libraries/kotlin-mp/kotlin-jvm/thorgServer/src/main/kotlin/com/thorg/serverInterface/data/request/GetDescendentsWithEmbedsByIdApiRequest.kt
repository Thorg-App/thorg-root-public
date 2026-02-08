package com.thorg.serverInterface.data.request

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * Current implementation works as:
 * includeSelf: Boolean = TRUE,
 * includeStubs: Boolean = FALSE, */
@Serializable
@Introspected
@Serdeable
data class GetDescendentsWithEmbedsByIdApiRequest(
  val id: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
