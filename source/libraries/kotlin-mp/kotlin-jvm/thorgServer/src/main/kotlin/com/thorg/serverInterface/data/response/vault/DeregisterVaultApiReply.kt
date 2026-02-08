package com.thorg.serverInterface.data.response.vault

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Vault
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API response for vault de-registration.
 *
 * @param vaultPath Absolute path to the de-registered vault, or null if no vault was registered at that path
 * @param vaultName Name of the de-registered vault, or null if no vault was registered at that path
 */
@Serializable
@Serdeable
data class DeregisterVaultApiReply(
  val vaultPath: String?,
  val vaultName: String?,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object {
    fun from(vault: Vault?): DeregisterVaultApiReply =
      DeregisterVaultApiReply(
        vaultPath = vault?.directory?.absoluteNormalizedPathStr,
        vaultName = vault?.name,
      )
  }
}
