package com.thorg.thorg.serverInterface.data.reply.graph

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.graph.apiPrep.data.RelationshipApi
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API reply representation of a relationship between nodes.
 */
@Serializable
@Serdeable
data class RelationshipApiReply(
  val type: GraphLinkType,
  val namedRelationship: NamedRelationshipReply? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun fromRelationshipApi(relationshipApi: RelationshipApi): RelationshipApiReply =
      RelationshipApiReply(
        type = relationshipApi.type,
        namedRelationship =
          relationshipApi.apiReadyRelationship?.let {
            NamedRelationshipReply.fromApiReadyRelationship(it)
          },
      )
  }
}
