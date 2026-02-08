package com.thorg.core.index.nameIndex.extensions

import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.impl.NoteNameIndexStateForDev

fun NoteNameIndexStateForDev.assertDirectIndexMaps(
  name: String,
  note: Note,
) {
  this.directIdxFromLowercase.assertMapContains(
    name,
    note,
  )
}

fun NoteNameIndexStateForDev.assertDirectIndexMaps(notes: List<Note>) {
  notes.forEach { note ->
    assertDirectIndexMaps(note.noteNameLowercase, note)
  }
}

fun NoteNameIndexStateForDev.assertDirectIndexDoesNotMap(name: String) {
  this.directIdxFromLowercase.assertMapDoesNotContain(name)
}

fun NoteNameIndexStateForDev.assertDirectIndexDoesNotMap(notes: List<Note>) {
  notes.forEach { note ->
    assertDirectIndexDoesNotMap(note.noteNameLowercase)
  }
}
