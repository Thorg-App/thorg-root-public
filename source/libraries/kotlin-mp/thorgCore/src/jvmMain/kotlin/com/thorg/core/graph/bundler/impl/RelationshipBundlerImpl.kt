package com.thorg.core.graph.bundler.impl

import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.bundler.RelationshipBundler
import com.thorg.core.graph.bundler.data.BundledRelationship
import com.thorg.core.graph.bundler.data.GraphBundledResult
import com.thorg.core.graph.bundler.data.GraphNodeWithRelationships
import com.thorg.core.graph.bundler.data.Relationship
import com.thorg.core.graph.bundler.data.TraversalDirection
import com.thorg.core.graph.traverserL1.data.ArrivalStep
import com.thorg.core.graph.traverserL1.data.GraphTraversalResult
import com.thorg.core.graph.traverserL1.data.StepIdentity

data class FromToPair(
  val fromNoteId: NoteId,
  val toNoteId: NoteId,
)

class RelationshipBundlerImpl : RelationshipBundler {
  override suspend fun bundle(result: GraphTraversalResult): GraphBundledResult {
    // Step 1: Extract all ArrivalSteps and create BundledRelationship objects
    val allRelationships = extractBundledRelationships(result)

    // Step 2: Group relationships by fromNoteId (outgoing)
    val outgoingRelationshipsByNode = allRelationships.groupBy { it.fromNoteId }

    // Step 3: Calculate the shortest distance from origin for each node
    val shortestDistances = calculateShortestDistances(result)

    // Step 4: Create GraphNodeWithRelationships for each node
    val nodesWithRelationships =
      result.nodes.map { traversalNode ->
        val noteId = traversalNode.note.id

        GraphNodeWithRelationships(
          note = traversalNode.note,
          isOriginNote = traversalNode.isOriginNote,
          arrivalPaths = traversalNode.arrivalPaths,
          outgoingRelationships = outgoingRelationshipsByNode[noteId] ?: emptyList(),
          shortestDistanceFromOrigin = shortestDistances[noteId] ?: Int.MAX_VALUE,
        )
      }

    return GraphBundledResult(nodes = nodesWithRelationships)
  }

  private fun extractBundledRelationships(result: GraphTraversalResult): List<BundledRelationship> {
    // Extract all ArrivalSteps from all arrival paths and deduplicate
    val allSteps =
      result.nodes
        .flatMap { node ->
          node.arrivalPaths.flatMap { arrivalPath ->
            arrivalPath.steps
          }
        }.dedupeByIdentity()
        .dedupeForwardBackwardRelationships()
        // Flip IDs of backward relationships.
        //
        // Note, when constructing the [Relationship] we will use directed relationship type
        // which will account for this flip. We need to do this flip ahead of time due to
        // needing to group relationships by (fromNoteId, toNoteId), in this function.
        .map { step -> flipIdsOfBackwardRelationships(step) }

    // Group steps by (fromNoteId, toNoteId) and convert to BundledRelationship
    val bundled =
      allSteps
        .groupBy { step -> FromToPair(step.fromNoteId, step.toNoteId) }
        .map { (nodePair, steps) ->
          val relationships =
            steps.map { step ->
              Relationship(
                directedRelationshipType = step.linkType.directedRelationshipType,
                evaluatedNoteLink = step.evaluatedNoteLink,
              )
            }

          BundledRelationship(
            fromNoteId = nodePair.fromNoteId,
            toNoteId = nodePair.toNoteId,
            relationships = relationships,
          )
        }

    return bundled
  }

  private fun calculateShortestDistances(result: GraphTraversalResult): Map<NoteId, Int> =
    result.nodes.associate { node ->
      val shortestDistance =
        if (node.isOriginNote) {
          0
        } else {
          // Find the arrival path with minimum number of steps
          node.arrivalPaths.minOfOrNull { arrivalPath ->
            arrivalPath.steps.size
          } ?: Int.MAX_VALUE
        }

      node.note.id to shortestDistance
    }
}

/**
 *
 * ## Why are we doing this?
 * Right now we get arrival paths, and we use those arrival steps to get steps between
 * the nodes to bundle.
 *
 * The problem is that the same step can be used in multiple arrival paths.
 *
 * Let's say we have a graph:
 * ```
 * Origin -> A -> B
 * ```
 * Now arrival paths are going to include:
 * ```
 * [
 *  [origin -> A]
 *  [origin -> A -> B]
 * ]
 * ```
 *
 * When we take all the steps that exist, we will have
 *
 * 1. Origin → A via UNNAMED_WIKI_LINK (step 1)
 * 2. Origin → A via UNNAMED_WIKI_LINK again (this is the first step of the path to B)
 *
 * Node B's path is: Origin → A → B, and the first step (Origin → A) is being counted again
 * as a separate relationship. Hence, for now we will deduplicate based on the [[StepIdentity]].
 *
 * In the future we can optimize this process, by having a more efficient traverser, if we don't
 * care about the full arrival paths, and only the depth from origin and the steps between nodes.
 * */
private fun Collection<ArrivalStep>.dedupeByIdentity(): Collection<ArrivalStep> =
  this.distinctBy { step ->
    StepIdentity(
      step.fromNoteId,
      step.toNoteId,
      step.linkType,
      step.evaluatedNoteLink,
    )
  }

/**
 * ## Forward/Backward Relationship Deduplication
 * [Dropping-incoming-relationships when forward relationship is present](thorg://notes/hdvc0b23br0olbjd70sqaj8)
 *
 * When the same EvaluatedNoteLink appears in both forward and backward direction steps,
 * we prefer the forward direction and drop the backward direction step.
 *
 * This handles the case where:
 * - note-C has [[note-A]] in its content (creates FORWARD step: C → A)
 * - We also discover the backlink (creates BACKWARD step: A → C)
 * - Both steps have the same EvaluatedNoteLink instance
 * - We keep only the forward step (C → A) and drop the backward step (A → C)
 *
 * ## Algorithm:
 * 1. Group steps by EvaluatedNoteLink (excluding null)
 * 2. For each group with same EvaluatedNoteLink:
 *    - If both FORWARD and BACKWARD directions exist, keep only FORWARD
 *    - If only one direction exists, keep all steps
 * 3. Steps with null EvaluatedNoteLink are not affected by this deduplication
 */
private fun Collection<ArrivalStep>.dedupeForwardBackwardRelationships(): Collection<ArrivalStep> {
  // Separate steps with and without EvaluatedNoteLink
  val (stepsWithLink, stepsWithoutLink) =
    this.partition { it.evaluatedNoteLink != null }

  // Group steps by EvaluatedNoteLink
  val dedupedStepsWithLink =
    stepsWithLink
      .groupBy { it.evaluatedNoteLink }
      .flatMap { (_, steps) ->
        // Check if we have both forward and backward directions for this EvaluatedNoteLink
        val forwardSteps =
          steps.filter {
            it.linkType.directedRelationshipType.traversalDirection == TraversalDirection.FORWARD
          }
        val backwardSteps =
          steps.filter {
            it.linkType.directedRelationshipType.traversalDirection == TraversalDirection.BACKWARD
          }

        when {
          // If we have both forward and backward, keep only forward
          forwardSteps.isNotEmpty() && backwardSteps.isNotEmpty() -> forwardSteps

          // Otherwise keep all steps (either only forward, only backward, or mixed with other directions)
          else -> steps
        }
      }

  // Combine deduplicated steps with link and steps without link
  return dedupedStepsWithLink + stepsWithoutLink
}

/**
 * Flips backward relationships by swapping fromNoteId and toNoteId.
 * This ensures all relationships point in their natural direction while preserving
 * the traversal direction information in the DirectedRelationshipType.
 *
 * For example:
 * - EMBED_INCOMING from B to A becomes EMBED from A to B (with BACKWARD direction)
 * - HIERARCHY_UP from child to parent becomes HIERARCHY_DOWN from parent to child (with BACKWARD direction)
 */
private fun flipIdsOfBackwardRelationships(step: ArrivalStep): ArrivalStep {
  if (step.linkType.directedRelationshipType.traversalDirection == TraversalDirection.BACKWARD) {
    return step.copy(
      fromNoteId = step.toNoteId,
      toNoteId = step.fromNoteId,
      // linkType already has the correct DirectedRelationshipType with BACKWARD direction
    )
  }
  return step
}
