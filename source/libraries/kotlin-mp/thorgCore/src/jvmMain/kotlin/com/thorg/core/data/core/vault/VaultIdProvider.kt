package com.thorg.core.data.core.vault

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.VaultId

/** [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm) */
@AnchorPoint("anchor_point.d0hjf6wbbrfeiriivbahumm")
interface VaultIdProvider {
  suspend fun getVaultId(
    vault: Vault,
    withPrefix: Boolean = false,
  ): VaultId
}
