package com.thorg.core.graph.traverserL1.impl

import com.thorg.core.data.core.NoteId

/**
 * Visitation tracking is going to hold the maximum [GraphWalker.remainingDepthForExploration]
 * that any graph walker had when they were walking through the node.
 *
 * Illustrate with example:
 *
 * Let's say we have relationship where:
 *
 * ```
 * A -->|embed| B
 * C -->|wl| B
 * B -->|wl| D
 * ```
 *
 * In above example, embed has journey depth of 10, while wl has journey depth of 5.
 *
 * We will perform the walk in a way of:
 * A --> B (through embed, embed depth at B=9)
 * B --> D (through wl, wl depth at D=0)
 *
 * C --> B (through wl, wl depth at B=4)
 *    - Now at this point we still have traversal budget left, and we can end up
 *      exploring to D again, which would be redundant. So we will look that
 *      B already has been explored with journey depth of 9, even though it was
 *      with different link type (embed vs wl). And we will STOP this walker at B.
 * */
class VisitationTracker {
  private val maxDepthPerNode = mutableMapOf<NoteId, Int>()

  fun recordVisit(currentWalker: GraphWalker) {
    val currentMax = maxDepthPerNode[currentWalker.currentNoteId] ?: -1

    if (currentWalker.remainingDepthForExploration > currentMax) {
      maxDepthPerNode[currentWalker.currentNoteId] = currentWalker.remainingDepthForExploration
    }
  }

  fun getPreviousMaxJourneyDepth(noteId: NoteId): Int? = maxDepthPerNode[noteId]
}
