package com.thorg.core.graph.traverserL2.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.graph.bundler.RelationshipBundler
import com.thorg.core.graph.bundler.data.GraphBundledResult
import com.thorg.core.graph.traverserL1.TraverserL1
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import com.thorg.core.graph.traverserL2.TraverserL2

@AnchorPoint("anchor_point.TraverserL2Impl")
class TraverserL2Impl(
  private val traverserL1: TraverserL1,
  private val relationshipBundler: RelationshipBundler,
) : TraverserL2 {
  @AnchorPoint("anchor_point.TraverserL2Impl.traverseBundled")
  override suspend fun traverseBundled(request: GraphNeighborhoodRequest): GraphBundledResult {
    val traversalResult = traverserL1.traverse(request)

    val bundle = relationshipBundler.bundle(traversalResult)

    return bundle
  }
}
