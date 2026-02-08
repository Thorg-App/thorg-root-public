package com.thorg.core.kernel.data.internalApi.vault

import com.thorg.core.data.core.Vault

/**
 * Result of a vault registration operation.
 *
 * @property vault The registered vault
 * @property rootMdCreated True if root.md was created during registration, false if it already existed
 */
data class VaultRegistrationResult(
  val vault: Vault,
  val rootMdCreated: Boolean,
)
