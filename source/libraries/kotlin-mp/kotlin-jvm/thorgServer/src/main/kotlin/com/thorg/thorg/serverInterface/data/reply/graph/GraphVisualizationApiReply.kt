package com.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonInclude
import com.thorg.core.graph.apiPrep.data.GraphResult
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API reply for graph visualization requests.
 * Contains nodes and edges ready for consumption by visualization libraries like React Flow.
 */
@Serializable
@Serdeable
data class GraphVisualizationApiReply(
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val nodes: List<GraphApiNodeReply>,
  /** Make sure edges are included even if they are empty. */
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val edges: List<GraphApiEdgeReply>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    /**
     * Converts GraphApiResult to API reply format.
     */
    fun fromGraphApiResult(result: GraphResult): GraphVisualizationApiReply =
      GraphVisualizationApiReply(
        nodes = result.nodes.map { GraphApiNodeReply.fromGraphApiNode(it) },
        edges = result.edges.map { GraphApiEdgeReply.fromGraphApiEdge(it) },
      )
  }
}
