package com.thorg.testsetup.extensions

import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.testsetup.linkIndex.LinkedTestNote
import io.kotest.common.runBlocking

fun DirectoryWorkspace.createVault(vaultName: String) {
  runBlocking {
    this.resolveDirectory(vaultName).mkdirs()

    // Create root note so that the vault has an id, see
    // [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm)
    LinkedTestNote.newNote(
      this,
      vaultName,
      "root",
    )
  }
}
