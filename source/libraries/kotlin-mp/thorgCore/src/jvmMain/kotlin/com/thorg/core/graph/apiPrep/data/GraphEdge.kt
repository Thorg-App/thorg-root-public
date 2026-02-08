package com.thorg.core.graph.apiPrep.data

import com.thorg.core.data.core.NoteId

/**
 * Represents an edge connection between nodes in the graph.
 *
 * Future Evolution - Connection Strength:
 * - Could add connectionStrength: Int to indicate relationship strength
 * - Strength could be calculated from: number of relationships, relationship types, hierarchy depth
 * - Would help view layer determine edge thickness/prominence
 * - Example: connectionStrength: Int // 1-10 scale
 */
data class GraphEdge(
  val fromNoteId: NoteId,
  val toNoteId: NoteId,
  /**
   * The content of relationships is envisioned to be used for view to determine the
   * style of relationships for example: backlink can be a dotted line, while embed
   * can be a thicker darker line. */
  val relationships: List<RelationshipApi>,
)
