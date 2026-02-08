package com.thorg.serverInterface.data.request

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.graph.traverserL1.data.DescendentsRequest
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Introspected
@Serdeable
data class GetDescendentsByIdApiRequest(
  val id: String,
  val includeSelf: Boolean = false,
  val includeStubs: Boolean = false,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toDescendentsRequest(): DescendentsRequest =
    DescendentsRequest(
      startingNoteId = id,
      includeSelf = includeSelf,
      includeStubs = includeStubs,
    )
}
