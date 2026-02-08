package com.thorg.core.visitHistory.data

import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryFile

/**
 * Abstraction that represents multiple [VisitHistoryFile]s belonging to a single note.
 *
 * ### Why single note can have multiple [VisitHistoryFile]s?
 * The most likely case for multiple visit files for a single note (for a single user)
 * is user using multiple machines. As we will keep visitation files separate per
 * machine to avoid merge conflicts. For more info on this see
 * [Visit History file Location](thorg://notes/cqgcad6pqaiwysbesyijq4n).
 *   */
data class VisitFilesForNote(
  val noteId: NoteId,
  val files: List<VisitHistoryFile>,
) {
  /**
   * Gets the last [VisitPair] across all files for this note.
   * Returns the pair with the latest focus timestamp.
   */
  fun getLastVisitPair(): VisitPair =
    files
      .map { it.readLastVisitPair() }
      .maxBy { it.focusTimestampMillis }
}
