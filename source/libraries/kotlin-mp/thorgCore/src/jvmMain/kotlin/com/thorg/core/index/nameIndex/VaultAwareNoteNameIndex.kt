package com.thorg.core.index.nameIndex

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault

/**
 * Abstraction on top of [NoteNameIndex] with easier to use methods when we
 * at times have vault name to filter hte notes to. */
interface VaultAwareNoteNameIndex {
  /**
   * When optional vault name is provided we filter the result to vaults
   * with matching name.
   *
   * @noteNameLowercase [Note.noteNameLowercase]
   * @vaultName [Vault.name]
   * */
  suspend fun notesForName(
    noteNameLowercase: String,
    vaultName: String?,
  ): List<Note>
}
