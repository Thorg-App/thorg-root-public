package com.thorg.core.graph.apiPrep.data

import com.thorg.core.data.core.NoteId

/**
 * Represents a node in the graph visualization.
 *
 * Future Evolution - Logical Emphasis:
 * - Will likely add emphasis/styling hints based on RURI score calculation
 * - Emphasis should be logical indicators, not visual styling to allow for view to
 *   be able to decide how to represent it.
 * - Example: emphasisLevel: EmphasisLevel
 */
data class GraphNode(
  val id: NoteId,
  val notePreview: NoteInGraphPreview,
  val isOriginNote: Boolean,
  val distanceFromClosestOrigin: Int,
)
