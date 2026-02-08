package com.thorg.core.graph.apiPrep.data

import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink

/**
 * API representation of a relationship between nodes in the graph.
 * Contains the relationship type and optional enriched named relationship metadata.
 */
data class RelationshipApi(
  val type: GraphLinkType,
  val evaluatedNoteLink: EvaluatedNoteLink?,
  val apiReadyRelationship: ApiReadyRelationship?,
)
