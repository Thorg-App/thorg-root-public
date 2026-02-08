package com.thorg.core.graph.bundler.data

import com.thorg.core.graph.traverserL1.data.GraphLinkType

data class DirectedRelationshipType(
  val type: RelationshipType,
  val traversalDirection: TraversalDirection,
)

/** This is going to be a subset of [GraphLinkType] */
enum class RelationshipType {
  EMBED,
  NAMED_WIKI_LINK,
  UNNAMED_WIKI_LINK,
  HIERARCHY_DOWN,
}

/** Encapsulates how we arrived to this path.
 *
 *  Let's say we have a graph of  note-A -> note-B
 *
 *  Where note-A has wiki link to note-B.
 *
 *  In this example note-B is origin note, So we will end up with relationship
 *  of WIKI_LINK from note-A to note-B, but with BACKWARDS traversal direction.
 *
 *  This should allow us to make it easier to graph the graph (still having the
 *  note-A points to note-B, while retaining the metadata about how the relationship
 *  was traversed).
 *  */
enum class TraversalDirection {
  FORWARD,
  BACKWARD,
}
