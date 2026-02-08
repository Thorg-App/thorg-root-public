package com.thorg.core.graph.traverserL1.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.ArrivalPath
import com.thorg.core.graph.traverserL1.data.ArrivalStep
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.graph.traverserL1.data.JourneyDepths
import com.thorg.core.graph.traverserL1.data.decrementFor
import com.thorg.core.graph.traverserL1.data.getDepthFor
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink

/**
 * [GraphWalker](thorg://notes/31irhjwhy4jixklusabckaq)
 *  */
@AnchorPoint("anchor_point.LgdyOSPRVUniIHWN3Jta5ve6")
class GraphWalker private constructor(
  val currentNoteId: NoteId,
  val originNoteId: NoteId,
  val journey: ArrivalPath,
  val depthBudget: JourneyDepths,
  /**
   * See [ArrivalStep.remainingDepthAtThisStep] */
  val remainingDepthForExploration: Int,
) {
  companion object {
    fun createForOrigin(
      originNoteId: NoteId,
      depthBudget: JourneyDepths,
    ): GraphWalker {
      val journey = ArrivalPath(originNoteId, emptyList())

      return GraphWalker(
        currentNoteId = originNoteId,
        originNoteId = originNoteId,
        journey = journey,
        depthBudget = depthBudget,
        remainingDepthForExploration = getRemainingDepthForExploration(journey),
      )
    }

    private fun getRemainingDepthForExploration(journey: ArrivalPath): Int =
      if (journey.steps.isEmpty()) {
        // Origin node - use max depth to ensure we explore
        Int.MAX_VALUE
      } else {
        journey.steps.last().remainingDepthAtThisStep
      }
  }

  fun isAllowedToExplore(
    visitationTracker: VisitationTracker,
    originNoteIds: List<NoteId>,
  ): Boolean {
    val noteId = this.currentNoteId
    val remainingDepth = this.remainingDepthForExploration
    val previousMaxDepth = visitationTracker.getPreviousMaxJourneyDepth(noteId)

    // If we reached an origin node, and it's not the starting point, stop exploration.
    // - We don't stop from the starting point since then we would NOT traverse from starting point.
    // - We do stop if we hit another origin node, since that other origin will have its own traversal.
    val isOrigin = this.currentNoteId in originNoteIds
    val hasHitAnotherOrigin = isOrigin && originNoteId != this.currentNoteId
    val allowedInRegardToTouchingOrigin = !hasHitAnotherOrigin

    // Are we allowed to explore regarding previous explorations that have been done for this node?
    val allowedInRegardToPrevious = previousMaxDepth == null || remainingDepth > previousMaxDepth

    // If we reached this node with remainingDepthAfterStep = 0, we should not explore further
    // This means we've used up our traversal depth for the step that brought us here
    val allowedInRegardToBudget = remainingDepth > 0

    return allowedInRegardToPrevious &&
      allowedInRegardToBudget &&
      allowedInRegardToTouchingOrigin
  }

  fun walkTowards(
    targetNoteId: NoteId,
    linkType: GraphLinkType,
    evaluatedNoteLink: EvaluatedNoteLink?,
  ): GraphWalker {
    val newDepthBudget = depthBudget.decrementFor(linkType)

    val newStep =
      ArrivalStep(
        fromNoteId = currentNoteId,
        toNoteId = targetNoteId,
        linkType = linkType,
        remainingDepthAtThisStep = newDepthBudget.getDepthFor(linkType),
        evaluatedNoteLink,
      )

    val newJourney =
      journey.copy(
        steps = journey.steps + newStep,
      )

    return GraphWalker(
      currentNoteId = targetNoteId,
      originNoteId = originNoteId,
      journey = newJourney,
      depthBudget = newDepthBudget,
      getRemainingDepthForExploration(newJourney),
    )
  }

  fun hasDepthBudgetFor(linkType: GraphLinkType): Boolean = depthBudget.getDepthFor(linkType) > 0
}
