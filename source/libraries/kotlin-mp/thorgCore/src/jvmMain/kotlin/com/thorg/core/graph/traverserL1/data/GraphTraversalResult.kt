package com.thorg.core.graph.traverserL1.data

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.dev_only.GlobalKernel
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import kotlinx.coroutines.runBlocking

data class GraphTraversalResult(
  val nodes: List<GraphTraversalNode>,
  val metadata: GraphTraversalMetadata,
)

data class GraphTraversalNode(
  val note: Note,
  val isOriginNote: Boolean,
  val arrivalPaths: List<ArrivalPath>,
) {
  override fun toString(): String {
    val prodReadyToString = note.noteNameOriginalCase + if (isOriginNote) " (ORIGIN)" else "" + arrivalPaths
    var finalString = prodReadyToString

//    if (GlobalKernel.shouldPullDebugData() && GlobalKernel.kernel != null) {
//      finalString = toDevString(GlobalKernel.kernel!!) + " " + finalString
//    }

    return finalString
  }

//  fun toDevString(kernel: ThorgKernel): String {
//    val localThis = this
//
//    return runBlocking {
//      val noteIdIndex = kernel.workspace().noteIdIndex
//
//      if (localThis.arrivalPaths.isEmpty()) return@runBlocking "No arrival paths for ${note.id} - ORIGIN"
//
//      return@runBlocking localThis.arrivalPaths
//        .map { arrivalPath ->
//          val steps = arrivalPath.steps
//          val accumulator = mutableListOf<String>()
//
//          steps.forEachIndexed { index, step ->
//            when (index) {
//              0 -> {
//                // First step: add fromNote, linkType, and toNote
//                accumulator.add(noteIdIndex.getByIdOrThrow(step.fromNoteId).noteNameOriginalCase)
//                accumulator.add("--${step.linkType}-->")
//                accumulator.add(noteIdIndex.getByIdOrThrow(step.toNoteId).noteNameOriginalCase)
//              }
//
//              else -> {
//                // Subsequent steps: add linkType and toNote (fromNote is already the previous toNote)
//                accumulator.add("--${step.linkType}-->")
//                accumulator.add(noteIdIndex.getByIdOrThrow(step.toNoteId).noteNameOriginalCase)
//              }
//            }
//          }
//
//          return@map accumulator.joinToString("")
//        }.joinToString { "\n" }
//    }
//  }
}

data class GraphTraversalMetadata(
  val totalNodesDiscovered: Int,
  val traversalTimeMs: Long,
)

/**
 * [ArrivalPath](thorg://notes/8kemksyfcl1zibtc00ew9ej)
 *
 * ### Why would we want arrival path and NOT just links between the node?
 * The main reason is with arrival path we know how many steps from an origin node the found node is.
 * */
@AnchorPoint("anchor_point.zqHWZtelWjbznHKATFe76gAl")
data class ArrivalPath(
  val originNoteId: NoteId,
  /**
   * Note: given that we start with origin we have already arrived at origin
   * without taking any steps hence this will be empty */
  val steps: List<ArrivalStep>,
)

data class StepIdentity(
  val fromNoteId: NoteId,
  val toNoteId: NoteId,
  val linkType: GraphLinkType,
  /**
   *  This becomes important when we have multiple links from the same note
   *  to the same note.
   *
   *  Example:
   *  ```md
   *  title: NoteA
   *  ---
   *
   *  Link #1 to same note: [[NoteB]]
   *
   *
   *  Link #2 to same note: [[NoteB]]
   *  ```
   *  */
  val evaluatedNoteLink: EvaluatedNoteLink?,
)

/** [ArrivalStep](thorg://notes/zg04xts80tiiz9vm4aoa2z6) */
@AnchorPoint("anchor_point.trA9x2ZChg96KPot1eMVj3PY")
data class ArrivalStep(
  val fromNoteId: NoteId,
  val toNoteId: NoteId,
  val linkType: GraphLinkType,
  /**
   * The remaining traversal depth budget at the moment we took this step to
   * arrive at this node. This depth is coming from the particular link type
   * that was used to take the step to this node. */
  val remainingDepthAtThisStep: Int,
  val evaluatedNoteLink: EvaluatedNoteLink?,
  var arrivalStepDebugInfo: ArrivalStepDebugInfo? = null,
) {
  init {
    if (GlobalKernel.shouldPullDebugData()) {
      arrivalStepDebugInfo =
        ArrivalStepDebugInfo(
          fromNote = GlobalKernel.getNoteFromId(fromNoteId),
          toNote = GlobalKernel.getNoteFromId(toNoteId),
        )
    }
  }
}

data class ArrivalStepDebugInfo(
  val fromNote: Note,
  val toNote: Note,
)
