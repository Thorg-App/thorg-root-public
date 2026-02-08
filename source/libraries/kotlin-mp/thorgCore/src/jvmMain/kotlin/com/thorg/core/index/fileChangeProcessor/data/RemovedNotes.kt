package com.thorg.core.index.fileChangeProcessor.data

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId

data class RemovedNotes(
  val notes: List<Note>,
) {
  fun toNoteIds(): List<NoteId> {
    return notes.map { it.id }
  }
}

/**
 * Notes that were inserted or updated.
 *
 * These imply that these notes exist.
 *
 * This is the combination of modified or added notes.
 *  */
data class UpsertedNotes(
  val notes: List<Note>,
)
