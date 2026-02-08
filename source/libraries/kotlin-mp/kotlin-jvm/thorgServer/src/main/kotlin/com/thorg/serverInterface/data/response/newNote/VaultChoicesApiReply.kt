package com.thorg.serverInterface.data.response.newNote

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.serverInterface.data.response.vault.VaultApiReply
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * Wrapper for list of vault choices.
 * Provides extensibility and better API design than returning raw lists.
 */
@Serializable
@Serdeable
data class VaultChoicesApiReply(
  val choices: List<VaultApiReply>,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)
}
