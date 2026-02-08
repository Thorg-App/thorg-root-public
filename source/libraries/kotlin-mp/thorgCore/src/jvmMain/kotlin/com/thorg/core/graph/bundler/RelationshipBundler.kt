package com.thorg.core.graph.bundler

import com.thorg.core.graph.bundler.data.GraphBundledResult
import com.thorg.core.graph.traverserL1.data.GraphTraversalResult

/**  */
interface RelationshipBundler {
  suspend fun bundle(result: GraphTraversalResult): GraphBundledResult
}
