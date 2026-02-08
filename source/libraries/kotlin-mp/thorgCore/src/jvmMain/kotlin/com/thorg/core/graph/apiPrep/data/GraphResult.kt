package com.thorg.core.graph.apiPrep.data

/**
 * Main result container for graph visualization API.
 * Contains all nodes and edges needed to render a graph visualization.
 */
data class GraphResult(
  val nodes: List<GraphNode>,
  val edges: List<GraphEdge>,
)
