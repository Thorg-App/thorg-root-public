package com.thorg.serverInterface.data.response.vault

import com.asgard.core.file.Directory
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Vault
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class VaultApiReply(
  val name: String,
  val path: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}

fun List<Vault>.toVaultApiRepply(): List<VaultApiReply> =
  this.map {
    VaultApiReply(
      name = it.name,
      path = it.directory.path.absoluteNormalizedPathStr,
    )
  }

fun List<Directory>.toDirectoryApiReply(): List<VaultApiReply> =
  this.map {
    VaultApiReply(
      name = it.name,
      path = it.path.absoluteNormalizedPathStr,
    )
  }
