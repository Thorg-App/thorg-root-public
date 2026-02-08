package com.thorg.core.data.core.vault.impl

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.encodeStructure

/** We don't serialize notes to avoid circular references when we aim to serialize a list of notes. */
class VaultSerializer : KSerializer<VaultImpl> {
  override val descriptor: SerialDescriptor =
    buildClassSerialDescriptor("Vault") {
      element(
        "directory",
        PrimitiveSerialDescriptor("directory", PrimitiveKind.STRING),
      )
    }

  override fun deserialize(decoder: Decoder): VaultImpl = throw RuntimeException("Not implemented as we dont serialize notes.")

  override fun serialize(
    encoder: Encoder,
    value: VaultImpl,
  ) {
    encoder.encodeStructure(descriptor) {
      encodeStringElement(descriptor, 0, value.directory.path.absoluteNormalizedPathStr)
    }
  }
}
