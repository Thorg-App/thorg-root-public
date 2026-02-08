package com.thorg.core.graph.bundler.data

import com.thorg.core.data.core.Note
import com.thorg.core.graph.bundler.RelationshipBundler
import com.thorg.core.graph.traverserL1.data.ArrivalPath

/** Look at [RelationshipBundler] for getting this object. */
data class GraphBundledResult(
  val nodes: List<GraphNodeWithRelationships>,
)

/** Look at [RelationshipBundler] for getting this object. */
data class GraphNodeWithRelationships(
  val note: Note,
  val isOriginNote: Boolean,
  val arrivalPaths: List<ArrivalPath>,
  // val incomingRelationships: List<BundledRelationship>,
  val outgoingRelationships: List<BundledRelationship>,
  val shortestDistanceFromOrigin: Int,
)
