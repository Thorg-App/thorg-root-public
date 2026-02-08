package com.thorg.serverInterface.data.request

import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable

/**
 * API request for graph visualization data.
 * Supports multiple origins with different journey depths per origin.
 */
@Introspected
@Serdeable
data class GraphVisualizationRequest(
  val origins: List<OriginWithDepth>,
) {
  /**
   * Converts API request to internal GraphNeighborhoodRequest.
   */
  fun toGraphNeighborhoodRequest(): GraphNeighborhoodRequest =
    GraphNeighborhoodRequest(
      originExplorationRequests = origins.map { it.toOriginExplorationRequest() },
    )
}
