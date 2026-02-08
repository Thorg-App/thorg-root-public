package com.thorg.core.graph.bundler.data

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.kernel.dev_only.GlobalKernel
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink

data class BundledRelationship(
  val fromNoteId: NoteId,
  val toNoteId: NoteId,
  val relationships: List<Relationship>,
  var debugInfo: DebugBundledRelationshipInfo? = null,
) {
  init {
    if (GlobalKernel.shouldPullDebugData()) {

      debugInfo =
        DebugBundledRelationshipInfo(
          fromNote = GlobalKernel.getNoteFromId(fromNoteId),
          toNote = GlobalKernel.getNoteFromId(toNoteId),
        )
    }
  }
}

data class DebugBundledRelationshipInfo(
  val fromNote: Note,
  val toNote: Note,
)

data class Relationship(
  val directedRelationshipType: DirectedRelationshipType,
  val evaluatedNoteLink: EvaluatedNoteLink?,
)
