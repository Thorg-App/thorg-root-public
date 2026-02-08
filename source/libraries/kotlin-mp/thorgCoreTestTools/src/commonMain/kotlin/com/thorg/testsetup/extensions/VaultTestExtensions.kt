package com.thorg.testsetup.extensions

import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Vault

fun Vault.filePathsForNoteNames(noteNames: List<String>): List<FilePath> {
  val dir = this.directory

  return noteNames.map { noteName ->
    dir.resolve("$noteName.md").path
  }
}
