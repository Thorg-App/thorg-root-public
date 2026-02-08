package com.thorg.core.graph.apiPrep.data

import com.thorg.core.data.core.NoteId

data class ApiReadyRelationship(
  val relationshipName: String,
  val leaderRelationshipNoteId: NoteId,
  val allRelationshipNoteIds: List<NoteId>,
)
