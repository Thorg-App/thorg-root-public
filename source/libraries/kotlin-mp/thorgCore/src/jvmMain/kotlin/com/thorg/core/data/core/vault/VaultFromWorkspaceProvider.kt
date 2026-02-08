package com.thorg.core.data.core.vault

import com.thorg.core.data.Workspace
import com.thorg.core.data.core.Vault

class VaultFromWorkspaceProvider(
  private val workspace: Workspace,
) : VaultGetter {
  override suspend fun getVaults(): List<Vault> = workspace.getVaults()
}
