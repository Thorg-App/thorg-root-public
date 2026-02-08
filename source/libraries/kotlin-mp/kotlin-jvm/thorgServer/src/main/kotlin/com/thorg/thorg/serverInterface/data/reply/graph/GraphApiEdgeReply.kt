package com.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.graph.apiPrep.data.GraphEdge
import com.thorg.thorg.serverInterface.data.reply.graph.RelationshipApiReply
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API reply representation of a graph edge.
 */
@Serializable
@Serdeable
data class GraphApiEdgeReply(
  val fromNoteId: String,
  val toNoteId: String,
  val relationships: List<RelationshipApiReply>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun fromGraphApiEdge(edge: GraphEdge): GraphApiEdgeReply =
      GraphApiEdgeReply(
        fromNoteId = edge.fromNoteId,
        toNoteId = edge.toNoteId,
        relationships = edge.relationships.map { RelationshipApiReply.fromRelationshipApi(it) },
      )
  }
}
