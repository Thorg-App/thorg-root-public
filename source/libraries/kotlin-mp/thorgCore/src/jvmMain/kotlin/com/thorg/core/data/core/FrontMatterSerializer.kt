package com.thorg.core.data.core

import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.InternalYamlMapSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Serializes [FrontMatter] as a natural JSON object by delegating to [InternalYamlMapSerializer].
 *
 * The underlying [InternalYamlMap] is serialized directly as a JSON object with string keys
 * and typed primitive values (numbers, booleans, strings, null).
 */
object FrontMatterSerializer : KSerializer<FrontMatter> {

  override val descriptor: SerialDescriptor =
    SerialDescriptor("com.thorg.core.data.core.FrontMatter", InternalYamlMapSerializer.descriptor)

  override fun serialize(encoder: Encoder, value: FrontMatter) {
    InternalYamlMapSerializer.serialize(encoder, value.data)
  }

  override fun deserialize(decoder: Decoder): FrontMatter {
    val map: InternalYamlMap = InternalYamlMapSerializer.deserialize(decoder)
    return FrontMatter(map)
  }
}
