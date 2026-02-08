package com.thorg.core.graph.traverserL1.impl

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.ArrivalPath
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.graph.traverserL1.data.GraphTraversalMetadata
import com.thorg.core.graph.traverserL1.data.GraphTraversalNode
import com.thorg.core.graph.traverserL1.data.GraphTraversalResult
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink

class ResultAccumulator(
  private val originNoteIds: List<NoteId>,
) {
  private val nodeToPathsMap = mutableMapOf<NoteId, MutableList<ArrivalPath>>()

  fun addArrival(currentWalker: GraphWalker) {
    addArrival(currentWalker.currentNoteId, currentWalker.journey)
  }

  fun addArrival(
    noteId: NoteId,
    arrivalPath: ArrivalPath,
  ) {
    nodeToPathsMap.getOrPut(noteId) { mutableListOf() }.add(arrivalPath)
  }

  suspend fun buildResult(
    noteResolver: suspend (NoteId) -> Note,
    traversalTimeMs: Long,
  ): GraphTraversalResult {
    val nodes =
      nodeToPathsMap.map { (noteId, paths) ->
        val note = noteResolver(noteId)
        val isOriginNote = noteId in originNoteIds
        val filteredPaths = filterDuplicatesBasedOnLastStep(paths.toList())

        GraphTraversalNode(
          note = note,
          isOriginNote = isOriginNote,
          arrivalPaths = filteredPaths,
        )
      }

    val metadata =
      GraphTraversalMetadata(
        totalNodesDiscovered = nodes.size,
        traversalTimeMs = traversalTimeMs,
      )

    return GraphTraversalResult(
      nodes = nodes,
      metadata = metadata,
    )
  }

  private sealed class FinalStepIdentity {
    data class Origin(
      val originNoteId: NoteId,
    ) : FinalStepIdentity()

    data class Step(
      val fromNoteId: NoteId,
      val linkType: GraphLinkType,
      val evaluatedNoteLink: EvaluatedNoteLink?,
    ) : FinalStepIdentity()
  }

  private fun ArrivalPath.getFinalStepIdentity(): FinalStepIdentity {
    val lastStep = steps.lastOrNull() ?: return FinalStepIdentity.Origin(originNoteId)

    return FinalStepIdentity.Step(
      fromNoteId = lastStep.fromNoteId,
      linkType = lastStep.linkType,
      evaluatedNoteLink = lastStep.evaluatedNoteLink,
    )
  }

  /** Refer to [multi-origin-anti-duplicate-paths](thorg://notes/uf5dcvitm60vyxa4fru5kum) */
  private fun filterDuplicatesBasedOnLastStep(paths: List<ArrivalPath>): List<ArrivalPath> {
    if (paths.size <= 1) return paths

    val deduped =
      paths
        .groupBy { it.getFinalStepIdentity() }
        .map { (_, pathsWithSameFinalStep) ->
          if (pathsWithSameFinalStep.size == 1) {
            pathsWithSameFinalStep.first()
          } else {
            val minLength = pathsWithSameFinalStep.minOf { it.steps.size }
            pathsWithSameFinalStep.first { it.steps.size == minLength }
          }
        }

    return deduped
  }
}
