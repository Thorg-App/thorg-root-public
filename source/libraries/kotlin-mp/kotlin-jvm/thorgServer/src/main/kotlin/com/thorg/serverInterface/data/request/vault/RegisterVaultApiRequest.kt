package com.thorg.serverInterface.data.request.vault

import com.asgard.core.file.directory
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API request to register a vault.
 *
 * @param path Absolute path to the directory to register as a vault
 */
@Serializable
@Serdeable
data class RegisterVaultApiRequest(
  val path: String,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toDirectory() = directory(path)
}
