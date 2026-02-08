package com.thorg.core.index.searchIndex

import com.thorg.core.data.core.NoteId

/**
 * Holds a note's ID and its OS filesystem modification timestamp.
 * Used for incremental re-indexing to detect file changes.
 *
 * @property noteId The unique identifier for the note (dendron ID)
 * @property osUpdatedMillis The OS-level file modification time in milliseconds
 */
data class NoteIdWithOsUpdated(
  val noteId: NoteId,
  val osUpdatedMillis: Long,
)
