package com.thorg.core.graph.traverserL1.data

import com.thorg.core.graph.bundler.data.DirectedRelationshipType
import com.thorg.core.graph.bundler.data.RelationshipType
import com.thorg.core.graph.bundler.data.TraversalDirection

enum class GraphLinkType(
  val priority: Int,
  val directedRelationshipType: DirectedRelationshipType,
  val requiresSpecialHandling: Boolean = false,
) {
  EMBED(
    1,
    DirectedRelationshipType(
      RelationshipType.EMBED,
      TraversalDirection.FORWARD,
    ),
  ),
  HIERARCHY_DOWN(
    2,
    DirectedRelationshipType(
      RelationshipType.HIERARCHY_DOWN,
      TraversalDirection.FORWARD,
    ),
  ),
  NAMED_WIKI_LINK(
    3,
    DirectedRelationshipType(
      RelationshipType.NAMED_WIKI_LINK,
      TraversalDirection.FORWARD,
    ),
  ),
  UNNAMED_WIKI_LINK(
    4,
    DirectedRelationshipType(
      RelationshipType.UNNAMED_WIKI_LINK,
      TraversalDirection.FORWARD,
    ),
  ),

  // TODO: Rename _INCOMING to _BACKWARD
  EMBED_INCOMING(
    5,
    DirectedRelationshipType(
      RelationshipType.EMBED,
      TraversalDirection.BACKWARD,
    ),
  ),
  NAMED_WIKI_LINK_INCOMING(
    6,
    DirectedRelationshipType(
      RelationshipType.NAMED_WIKI_LINK,
      TraversalDirection.BACKWARD,
    ),
  ),
  UNNAMED_WIKI_LINK_INCOMING(
    7,
    DirectedRelationshipType(
      RelationshipType.UNNAMED_WIKI_LINK,
      TraversalDirection.BACKWARD,
    ),
  ),

  /**
   * When we traverse the graph we don't want to display ancestors of every node that we
   * have linked to. Hence, HIERARCHY_UP requires special processing. In initial
   * iteration this special processing consists of going up the hierarchy only
   * for origin nodes. */
  HIERARCHY_UP(
    8,
    DirectedRelationshipType(
      RelationshipType.HIERARCHY_DOWN,
      TraversalDirection.BACKWARD,
    ),
    requiresSpecialHandling = true,
  ),
  ;

  fun getReverse(): GraphLinkType =
    when (this) {
      EMBED -> EMBED_INCOMING
      HIERARCHY_DOWN -> HIERARCHY_UP
      NAMED_WIKI_LINK -> NAMED_WIKI_LINK_INCOMING
      UNNAMED_WIKI_LINK -> UNNAMED_WIKI_LINK_INCOMING
      EMBED_INCOMING -> EMBED
      NAMED_WIKI_LINK_INCOMING -> NAMED_WIKI_LINK
      UNNAMED_WIKI_LINK_INCOMING -> UNNAMED_WIKI_LINK
      HIERARCHY_UP -> HIERARCHY_DOWN
    }
}
