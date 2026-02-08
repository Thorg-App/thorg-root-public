package com.thorg.core.graph.traverserL2

import com.thorg.core.graph.bundler.data.GraphBundledResult
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest

interface TraverserL2 {
  /**
   * Traverses the graph according to the request and bundles the results.
   * Combines the traverse method from TraverserL1 with the bundle method from RelationshipBundler.
   */
  suspend fun traverseBundled(request: GraphNeighborhoodRequest): GraphBundledResult
}
