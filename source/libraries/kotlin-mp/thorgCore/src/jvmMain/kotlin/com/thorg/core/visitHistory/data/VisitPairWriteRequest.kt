package com.thorg.core.visitHistory.data

import com.thorg.core.data.core.NoteId

/**
 * Request to write a [VisitPair] to the visit history file.
 *
 * Contains both the pair data and the note ID needed to determine
 * which file to write to.
 */
data class VisitPairWriteRequest(
  val visitPair: VisitPair,
  val noteId: NoteId,
)
