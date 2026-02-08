package com.thorg.core.testutil

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.thorg.core.data.Workspace
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.exception.UnableToGetVaultException

/**
 * Returns vault by the given name or throws if there are no vaults or
 * more than one vault by the given name.  */
suspend fun Workspace.singleVaultByName(name: String): Vault {
  val vaults = this.getVaults().filter { it.name == name }

  if (vaults.isEmpty()) {
    throw UnableToGetVaultException(
      MessageWithValues(
        "Expected to find a vault by name, but there were no vaults.",
        Val(name, ValType.VAULT_NAME),
      ),
    )
  }

  if (vaults.size > 1) {
    throw UnableToGetVaultException(
      MessageWithValues(
        "Expected to find a single vault by the name. " +
          "But there were ${vaults.size} matching vaults.",
        Val(name, ValType.VAULT_NAME),
      ),
    )
  }

  return vaults.first()
}

suspend fun Workspace.singleNoteByNameInVault(
  noteName: String,
  vaultName: String,
): Note {
  val matchingNotes = getNotesForSingleVault(vaultName).filter { it.noteNameLowercase == noteName.lowercase() }
  if (matchingNotes.size != 1) {
    throw AssertionError(
      "Expected the vault=$vaultName to contain a single note with name " +
        "$noteName, (ignoring case) but it contained ${matchingNotes.size}.",
    )
  }
  return matchingNotes.first()
}

private suspend fun Workspace.getNotesForSingleVault(vaultName: String): List<Note> {
  val vault = singleVaultByName(vaultName)
  val vaultDir = vault.directory

  return this.notes().filter { it.fullFilePathStr!!.startsWith(vaultDir.absoluteNormalizedPathStr) }
}
