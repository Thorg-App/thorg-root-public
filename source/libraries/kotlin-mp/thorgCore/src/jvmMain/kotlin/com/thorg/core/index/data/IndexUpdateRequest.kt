package com.thorg.core.index.data

import com.thorg.core.data.core.Note

data class IndexUpdateRequest(
  val addedOrModifiedNotes: List<Note>,
  val deletedNoteIDs: List<String>,
) {
  fun isNotEmpty(): Boolean = addedOrModifiedNotes.isNotEmpty() || deletedNoteIDs.isNotEmpty()
}
