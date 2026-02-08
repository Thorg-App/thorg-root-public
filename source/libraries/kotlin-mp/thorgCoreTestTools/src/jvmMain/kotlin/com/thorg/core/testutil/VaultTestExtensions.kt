package com.thorg.core.testutil

import com.thorg.core.data.core.Vault

fun Vault.shouldHaveNoteFileWithFileName(fileName: String) {
  val isFound = this.noteCandidateFiles().any { it.name == fileName }

  if (!isFound) {
    throw AssertionError(
      "Expected the vault=${this.name} to contain a note file with name $fileName, but it did not.",
    )
  }
}
