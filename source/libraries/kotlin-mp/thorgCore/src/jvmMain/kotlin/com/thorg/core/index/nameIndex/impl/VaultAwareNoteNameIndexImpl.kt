package com.thorg.core.index.nameIndex.impl

import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.nameIndex.VaultAwareNoteNameIndex

class VaultAwareNoteNameIndexImpl(
  private val noteNameIndex: NoteNameIndex,
) : VaultAwareNoteNameIndex {
  override suspend fun notesForName(
    noteNameLowercase: String,
    vaultName: String?,
  ): List<Note> {
    val notes = noteNameIndex.notesForName(noteNameLowercase)

    return if (vaultName != null) {
      notes.filter { it.vault.name == vaultName }
    } else {
      notes
    }
  }
}
