package com.thorg.core.graph.apiPrep.resolver

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.markdown.resolve.data.DirectTargets

/**
 * Resolved data regarding named relationship type of notes..
 *
 * ```
 * [[rel.X]]
 * ```
 *
 * Related:
 * - [Named Link](thorg://notes/mll2tbr82vwxzqlq6tkgiat)
 * */
data class ApiReadyNamedRelationshipData(
  /**
   * We could have multiple direct targets for a single rel.X note in which case we will
   * pick a single rel.X note to be deemed the leader note. We will use this note
   * to get the name of relationship to show in the API.
   * */
  val leaderNote: Note,
  val allRelationshipNoteIds: List<NoteId>,
)

class MultiTargetOfNamedRelationshipResolver(
  private val noteIdIndex: NoteIdIndex,
) {
  suspend fun resolve(relationshipNotes: DirectTargets): ApiReadyNamedRelationshipData? {
    val allNoteIds = relationshipNotes.ids().toList()

    if (allNoteIds.isEmpty()) {
      return null
    }

    val leaderNoteId = allNoteIds.first()
    val leaderNote = noteIdIndex.getById(leaderNoteId) ?: return null

    return ApiReadyNamedRelationshipData(
      leaderNote = leaderNote,
      allRelationshipNoteIds = allNoteIds,
    )
  }
}
