package com.thorg.core.data.core.vault

import com.thorg.core.data.core.Vault

interface VaultGetter {
  suspend fun getVaults(): List<Vault>
}
