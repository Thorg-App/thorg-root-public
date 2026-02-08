package com.thorg.core.visitHistory.data

import com.thorg.core.data.core.NoteId

/**
 * Bundle of visit pairs for multiple notes.
 *
 * Each note maps to a list of [VisitPair] representing completed visits.
 */
data class VisitPairsBundle(
  val pairsForNote: Map<NoteId, List<VisitPair>>,
) {
  fun allFlat(): List<VisitPair> = pairsForNote.values.flatten()

  fun forNote(noteId: NoteId): List<VisitPair> = pairsForNote[noteId] ?: emptyList()
}
