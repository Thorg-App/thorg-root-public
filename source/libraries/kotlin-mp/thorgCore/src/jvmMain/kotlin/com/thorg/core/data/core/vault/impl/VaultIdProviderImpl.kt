package com.thorg.core.data.core.vault.impl

import com.thorg.core.data.PathToNoteMap
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.VaultId
import com.thorg.core.data.core.vault.VaultIdProvider

class VaultIdProviderImpl(
  val pathToNoteMap: PathToNoteMap,
) : VaultIdProvider {
  /**
   * [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm)
   * */
  override suspend fun getVaultId(
    vault: Vault,
    withPrefix: Boolean,
  ): VaultId {
    val note =
      pathToNoteMap.getNoteForFile(
        vault.directory.resolve("root.md"),
      )

    var prefix = ""
    if (withPrefix) {
      prefix = "vaultid_"
    }

    return VaultId(prefix + note.id)
  }
}
