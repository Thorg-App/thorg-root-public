package com.thorg.serverInterface.data.response.vault

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.kernel.data.internalApi.vault.VaultRegistrationResult
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API response for vault registration.
 *
 * @param vaultPath Absolute path to the registered vault
 * @param vaultName Name of the registered vault
 * @param rootMdCreated True if root.md was created during registration, false if it already existed
 */
@Serializable
@Serdeable
data class RegisterVaultApiReply(
  val vaultPath: String,
  val vaultName: String,
  val rootMdCreated: Boolean,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun from(result: VaultRegistrationResult): RegisterVaultApiReply =
      RegisterVaultApiReply(
        vaultPath = result.vault.directory.absoluteNormalizedPathStr,
        vaultName = result.vault.name,
        rootMdCreated = result.rootMdCreated,
      )
  }
}
