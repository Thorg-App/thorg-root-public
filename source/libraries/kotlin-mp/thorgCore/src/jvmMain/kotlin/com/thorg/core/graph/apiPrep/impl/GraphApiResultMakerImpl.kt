package com.thorg.core.graph.api.impl

import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.apiPrep.GraphApiResultMaker
import com.thorg.core.graph.apiPrep.data.*
import com.thorg.core.graph.apiPrep.resolver.MultiTargetOfNamedRelationshipResolver
import com.thorg.core.graph.bundler.data.*
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.index.NoteIdIndex

class GraphApiResultMakerImpl(
  private val noteIdIndex: NoteIdIndex,
) : GraphApiResultMaker {
  private val relationshipResolver = MultiTargetOfNamedRelationshipResolver(noteIdIndex)

  /**
   * Converts GraphBundledResult to GraphApiResult.
   */
  override suspend fun makeGraphApiResult(bundledResult: GraphBundledResult): GraphResult {
    val nodes = createApiNodes(bundledResult.nodes)
    val edges = createApiEdges(bundledResult.nodes)

    return GraphResult(
      nodes = nodes,
      edges = edges,
    )
  }

  private fun createApiNodes(graphNodes: List<GraphNodeWithRelationships>): List<GraphNode> =
    graphNodes
      .map { graphNode ->
        GraphNode(
          id = graphNode.note.id,
          notePreview =
            NoteInGraphPreview(
              id = graphNode.note.id,
              title = graphNode.note.title,
            ),
          isOriginNote = graphNode.isOriginNote,
          distanceFromClosestOrigin = graphNode.shortestDistanceFromOrigin,
        )
      }

  private suspend fun createApiEdges(graphNodes: List<GraphNodeWithRelationships>): List<GraphEdge> {
    val edgeMap = mutableMapOf<EdgeKey, MutableList<Relationship>>()
    val noteIds = graphNodes.map { it.note.id }.toSet()

    // Collect all relationships and group by edge (from/to pair)
    graphNodes.forEach { node ->
      node.outgoingRelationships.forEach { bundledRel ->
        if (bundledRel.toNoteId in noteIds) {
          val edgeKey = EdgeKey(bundledRel.fromNoteId, bundledRel.toNoteId)

          edgeMap.getOrPut(edgeKey) { mutableListOf() }.addAll(bundledRel.relationships)
        }
      }
    }

    // Convert to API edges
    return edgeMap.map { (edgeKey, relationships) ->
      GraphEdge(
        fromNoteId = edgeKey.fromNoteId,
        toNoteId = edgeKey.toNoteId,
        relationships =
          relationships.distinct().map { relationship ->
            convertToRelationshipApi(relationship)
          },
      )
    }
  }

  private suspend fun convertToRelationshipApi(relationship: Relationship): RelationshipApi {
    val apiReadyRelationship =
      relationship.evaluatedNoteLink
        ?.namedRelationship
        ?.let { namedRel ->
          relationshipResolver.resolve(namedRel.relationshipNotes)
        }?.let { resolvedData ->
          ApiReadyRelationship(
            relationshipName = resolvedData.leaderNote.title,
            leaderRelationshipNoteId = resolvedData.leaderNote.id,
            allRelationshipNoteIds = resolvedData.allRelationshipNoteIds,
          )
        }

    return RelationshipApi(
      // TODO: refactor this to use relationship instead of going back to graph link type.
      type = toGraphLinkType(relationship.directedRelationshipType),
      evaluatedNoteLink = relationship.evaluatedNoteLink,
      apiReadyRelationship = apiReadyRelationship,
    )
  }

  /**
   * Helper data class to represent unique edges in the graph.
   */
  private data class EdgeKey(
    val fromNoteId: NoteId,
    val toNoteId: NoteId,
  )

  /**
   * TODO: this method should get refactored out, and client should use DirectedRelationshipType.
   *
   * Converts DirectedRelationshipType back to GraphLinkType for API compatibility.
   * This reconstructs the appropriate GraphLinkType based on the relationship type
   * and traversal direction.
   */
  private fun toGraphLinkType(directedRelationshipType: DirectedRelationshipType): GraphLinkType =
    when (directedRelationshipType.type) {
      RelationshipType.EMBED -> GraphLinkType.EMBED
      RelationshipType.NAMED_WIKI_LINK -> GraphLinkType.NAMED_WIKI_LINK
      RelationshipType.UNNAMED_WIKI_LINK -> GraphLinkType.UNNAMED_WIKI_LINK
      RelationshipType.HIERARCHY_DOWN -> GraphLinkType.HIERARCHY_DOWN
    }
}
