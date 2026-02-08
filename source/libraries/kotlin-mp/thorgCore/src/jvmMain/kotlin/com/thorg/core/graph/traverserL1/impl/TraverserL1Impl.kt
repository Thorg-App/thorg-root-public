@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core.graph.traverserL1.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.SingleUse
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.extensions.descendentIdsIncludingSelf
import com.thorg.core.data.extensions.embeddedTargetNotes
import com.thorg.core.data.extensions.filterByIncludeStubs
import com.thorg.core.graph.traverserL1.TraverserL1
import com.thorg.core.graph.traverserL1.data.ArrivalPath
import com.thorg.core.graph.traverserL1.data.ArrivalStep
import com.thorg.core.graph.traverserL1.data.DescendentsRequest
import com.thorg.core.graph.traverserL1.data.DescendentsResponse
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.graph.traverserL1.data.GraphNeighborhoodRequest
import com.thorg.core.graph.traverserL1.data.GraphTraversalResult
import com.thorg.core.graph.traverserL1.exception.NoteNotFoundException
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.NamedRelationship
import kotlinx.coroutines.CancellationException
import kotlin.time.Clock

/**
 * Represents a relationship from one note to another during graph traversal.
 */
private data class GraphRelationship(
  val targetNoteId: NoteId,
  val linkType: GraphLinkType,
  val namedRelationship: NamedRelationship?,
  val evaluatedNoteLink: EvaluatedNoteLink?,
)

class TraverserL1Impl(
  val outFactory: OutFactory,
  val noteIdIndex: NoteIdIndex,
) : TraverserL1 {
  override suspend fun descendents(descendentsRequest: DescendentsRequest): DescendentsResponse {
    val collectingListDFS = mutableListOf<Note>()

    val rootHierarchyNote = noteIdIndex.getByIdOrThrow(descendentsRequest.startingNoteId)

    if (descendentsRequest.includeSelf) {
      collectingListDFS.add(rootHierarchyNote)
    }

    collectDescendents(
      rootHierarchyNote,
      collectingListDFS,
    )

    return DescendentsResponse(
      collectingListDFS.filterByIncludeStubs(descendentsRequest.includeStubs),
    )
  }

  override suspend fun descendentsWithEmbeds(startingNoteId: NoteId): List<Note> {
    // Refer to  [DescendentsWithEmbedsTraverser](thorg://notes/n2ofbfkzog3oroq1ixbfit6)
    // on implementation approach.
    val rootHierarchyNote = noteIdIndex.getByIdOrThrow(startingNoteId)
    val descendentsIds = rootHierarchyNote.descendentIdsIncludingSelf()

    return DescendentsWithEmbedsTraverserObject(
      outFactory,
      rootHierarchyNote,
      descendentsIds,
      noteIdIndex,
    ).gather()
  }

  override suspend fun traverse(request: GraphNeighborhoodRequest): GraphTraversalResult {
    val startTime = Clock.System.now().toEpochMilliseconds()
    val out = outFactory.getOutForClass(TraverserL1Impl::class)

    out.info(
      "starting_graph_traversal",
      Val(request.originNoteIds.size, ValType.COUNT),
      Val(request.originExplorationRequests.toString(), ValType.FILE_NAME_USER_AGNOSTIC),
    )

    val resultAccumulator = ResultAccumulator(request.originNoteIds)

    // Phase 1: Collect ancestors for origin nodes
    for (originExplorationRequest in request.originExplorationRequests) {
      val originNote =
        try {
          noteIdIndex.getByIdOrThrow(originExplorationRequest.originNoteId)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          throw NoteNotFoundException(originExplorationRequest.originNoteId, e)
        }

      collectAncestors(
        originNote,
        originExplorationRequest.allowedJourneyDepths.hierarchyUpForOrigins,
        resultAccumulator,
      )
    }

    // Phase 2: Main traversal from origin nodes
    val visitationTracker = VisitationTracker()

    for (originExplorationRequest in request.originExplorationRequests) {
      val initialWalker =
        GraphWalker.createForOrigin(
          originNoteId = originExplorationRequest.originNoteId,
          depthBudget = originExplorationRequest.allowedJourneyDepths,
        )

      traverseFromWalker(
        initialWalker,
        resultAccumulator,
        visitationTracker,
        request.originNoteIds,
      )
    }

    val result =
      resultAccumulator.buildResult(
        noteResolver = { noteId ->
          noteIdIndex.getByIdOrThrow(noteId)
        },
        traversalTimeMs = Clock.System.now().toEpochMilliseconds() - startTime,
      )

    out.info(
      "completed_graph_traversal",
      Val(result.metadata.totalNodesDiscovered, ValType.COUNT),
      Val(Clock.System.now().toEpochMilliseconds() - startTime, ValType.METRIC_MILLIS),
    )

    return result
  }

  private suspend fun collectAncestors(
    originNote: Note,
    maxDepth: Int,
    resultAccumulator: ResultAccumulator,
  ) {
    if (maxDepth <= 0) return

    val initialPath = ArrivalPath(originNote.id, emptyList())

    collectAncestorsRecursively(
      originNote,
      originNote.id,
      initialPath,
      maxDepth,
      resultAccumulator,
    )
  }

  private suspend fun collectAncestorsRecursively(
    currentNote: Note,
    originNoteId: NoteId,
    currentPath: ArrivalPath,
    remainingDepth: Int,
    resultAccumulator: ResultAccumulator,
  ) {
    if (remainingDepth <= 0) return

    val parents = currentNote.parents()

    for (parent in parents) {
      // Build the arrival step similar to GraphWalker.walkTowards()
      val arrivalStep =
        ArrivalStep(
          fromNoteId = currentNote.id,
          toNoteId = parent.id,
          linkType = GraphLinkType.HIERARCHY_UP,
          remainingDepthAtThisStep = remainingDepth - 1,
          evaluatedNoteLink = null,
        )

      // Create extended path similar to GraphWalker.walkTowards()
      val extendedPath =
        currentPath.copy(
          steps = currentPath.steps + arrivalStep,
        )

      // Record the arrival at parent
      resultAccumulator.addArrival(parent.id, extendedPath)

      // Recursively collect ancestors from the parent
      collectAncestorsRecursively(
        parent,
        originNoteId,
        extendedPath,
        remainingDepth - 1,
        resultAccumulator,
      )
    }
  }

  private suspend fun traverseFromWalker(
    walker: GraphWalker,
    resultAccumulator: ResultAccumulator,
    visitationTracker: VisitationTracker,
    originNoteIds: List<NoteId>,
  ) {
    // Use queue-based (BFS) approach to fix premature visitation tracking that happened in plain DFS.
    val queue = mutableListOf<GraphWalker>()
    queue.add(walker)

    while (queue.isNotEmpty()) {
      val currentWalker = queue.removeFirst()

      // ALWAYS record arrival at current node (this is about arriving TO the node)
      resultAccumulator.addArrival(currentWalker)

      if (!currentWalker.isAllowedToExplore(visitationTracker, originNoteIds)) {
        // Also, while this checks whether node is allowed to explore, we will also
        // be doing checks per relationship type, of whether we can explore further.
        continue
      }

      // Record this visit when we actually explore FROM the node, if we don't explore from the
      // node than the visit is not going to stop someone else from exploring from it. And
      // visitation tracking is here to stop further exploration from this node.
      visitationTracker.recordVisit(currentWalker)

      val relationships = gatherRelationshipFromCurrentNote(currentWalker.currentNoteId)

      for (relationship in relationships) {
        // Check if walker has depth budget for the particular relationship type to explore.
        if (!currentWalker.hasDepthBudgetFor(relationship.linkType)) {
          continue
        }

        // Create new walker and add to queue (don't record visit yet)
        val newWalker =
          currentWalker.walkTowards(
            relationship.targetNoteId,
            relationship.linkType,
            relationship.evaluatedNoteLink,
          )

        queue.add(newWalker)
      }
    }
  }

  private suspend fun gatherRelationshipFromCurrentNote(noteId: NoteId): List<GraphRelationship> {
    val currentNote = noteIdIndex.getByIdOrThrow(noteId)

    // Gather all relationships from current node.
    val relationships = mutableListOf<GraphRelationship>()
    // Hierarchy down (children)
    for (child in currentNote.children()) {
      relationships.add(
        GraphRelationship(
          child.id,
          GraphLinkType.HIERARCHY_DOWN,
          null,
          null,
        ),
      )
    }
    // Outgoing links (embeds and wiki links)
    val outgoingLinks = currentNote.outgoingLinks()
    // TODO: see if we can remove the sorted here and just use unsorted.
    for (link in outgoingLinks.sortedLinks) {
      for (targetNoteId in link.directTargets.ids()) {
        relationships.add(
          GraphRelationship(
            targetNoteId,
            link.linkType,
            link.namedRelationship,
            link,
          ),
        )
      }
    }

    // Incoming backlinks
    val incomingBacklinks = currentNote.incomingBacklinks()
    for (link in incomingBacklinks.links) {
      // Link type is always going to be relationship from origin to target. However, here
      // we are dealing with incoming links so we need the reverse link type.
      //
      // Example:
      // Let's say we have [A ->|wl| B], and here we are dealing with B. When we get the
      // link type we would have "WikiLink" while in this case from perspective of B we
      // want to have "IncomingWikiLink" as the link type.
      val linkType = link.linkType.getReverse()

      relationships.add(
        GraphRelationship(
          link.originId,
          linkType,
          link.namedRelationship,
          link,
        ),
      )
    }

    return relationships
  }

  suspend fun collectDescendents(
    note: Note,
    collectingList: MutableList<Note>,
  ) {
    // We aren't including self here as we are collecting descendents in this function.
    //
    // We are sorting by name for now to have predictable order. In the future we will
    // likely want to support some sort of priority on children. (possibly recorded in
    // frontmatter, I believe Dendron had a named frontmatter field for this already,
    // don't remember which one though)
    val children =
      note
        .children()
        .sortedBy { it.noteNameOriginalCase }

    children.forEach {
      // Add the immediate child to the list
      collectingList.add(it)

      // Dive deeper to collect the children of this child.
      collectDescendents(it, collectingList)
    }
  }
}

/**
 * [DescendentsWithEmbedsTraverser](thorg://notes/n2ofbfkzog3oroq1ixbfit6)
 *
 * For now will:
 *  - include self.
 *  - include all embeds (in self and descendents).
 *    - does NOT descendent into descendents of embeds.
 *  - include all descendents.
 *  */
@SingleUse
@AnchorPoint("anchor_point.CaEixbesOaFeQqPyi3snhOaT")
private class DescendentsWithEmbedsTraverserObject(
  private val outFactory: OutFactory,
  private val rootHierarchyNote: Note,
  private val descendentsIdsIncludingSelf: Set<NoteId>,
  private val noteIdIndex: NoteIdIndex,
  private val visitedIds: MutableSet<NoteId> = mutableSetOf(),
  private val collectedNotesInOrder: MutableList<Note> = mutableListOf(),
) {
  val out = outFactory.getOutForClass(DescendentsWithEmbedsTraverserObject::class)

  suspend fun gather(): List<Note> {
    diveIntoDescendentsSideDivingIntoEmbeds(rootHierarchyNote)

    return collectedNotesInOrder
  }

  private suspend fun diveIntoDescendentsSideDivingIntoEmbeds(currentNote: Note) {
    if (currentNote.id in visitedIds) {
      out.warn(
        "We should not be running into this as we are going down the descendent hierarchy, hierarchies are note expected to have cycles.",
      )
      return
    }

    // We first want to record the note itself (part of descendent hierarchy).
    recordNote(currentNote)

    // Then we want to dive into the embeds of this note.
    currentNote
      .embeddedTargetNotes(this.noteIdIndex)
      .forEach {
        sideDiveIntoEmbeds(it)
      }

    // After we processed the embeds we want to dive deeper into the children of this
    // note recursively to collect all descendents.
    currentNote.children().forEach { child ->
      diveIntoDescendentsSideDivingIntoEmbeds(child)
    }
  }

  suspend fun sideDiveIntoEmbeds(embed: Note) {
    if (visitedIds.contains(embed.id)) {
      // We are diving through embed links on this pathway, which are allowed to have cycles.
      return
    }

    if (descendentsIdsIncludingSelf.contains(embed.id)) {
      // If some embed embeds a descendent of original hierarchy, we want that note to be
      // added in order of original hierarchy rather than at the time it is embedded,
      // Hence, we won't add it while side diving into embeds.
      return
    }

    recordNote(embed)

    // We want to recursively dive into the embeds of embed.
    embed
      .embeddedTargetNotes(this.noteIdIndex)
      .forEach {
        sideDiveIntoEmbeds(it)
      }
  }

  private fun recordNote(currentNote: Note) {
    collectedNotesInOrder.add(currentNote)
    visitedIds.add(currentNote.id)
  }
}
