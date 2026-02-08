package com.thorg.core.graph.apiPrep

import com.thorg.core.graph.apiPrep.data.GraphResult
import com.thorg.core.graph.bundler.data.GraphBundledResult

/**
 * Converts TraverserL2's GraphBundledResult into GraphApiResult for graph visualization.
 *
 * Responsibilities:
 * - Convert graph data to API format
 * - Calculate distance from closest origin for each node
 * - Bundle relationships per edge (multiple relationships → single edge)
 * - Create minimal note previews for graph display
 */
interface GraphApiResultMaker {
  suspend fun makeGraphApiResult(bundledResult: GraphBundledResult): GraphResult
}
