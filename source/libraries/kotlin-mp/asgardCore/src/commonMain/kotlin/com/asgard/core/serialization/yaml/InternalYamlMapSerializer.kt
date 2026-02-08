package com.asgard.core.serialization.yaml

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonObject

/**
 * Serializes [InternalYamlMap] to/from a JSON object with string keys.
 * Delegates conversion logic to [toJsonElement] and [fromJsonElement].
 */
object InternalYamlMapSerializer : KSerializer<InternalYamlMap> {

  override val descriptor: SerialDescriptor =
    buildClassSerialDescriptor("com.asgard.core.serialization.yaml.InternalYamlMap")

  override fun serialize(encoder: Encoder, value: InternalYamlMap) {
    val jsonEncoder = encoder.requireJsonEncoder("InternalYamlMapSerializer")
    jsonEncoder.encodeJsonElement(toJsonElement(value))
  }

  override fun deserialize(decoder: Decoder): InternalYamlMap {
    val jsonDecoder = decoder.requireJsonDecoder("InternalYamlMapSerializer")
    val jsonElement = jsonDecoder.decodeJsonElement()
    if (jsonElement !is JsonObject) {
      throw AsgardIllegalStateException(
        "Expected JSON object for InternalYamlMap deserialization",
        Val(jsonElement::class.simpleName ?: "unknown", ValType.CLASS),
      )
    }
    // fromJsonElement(JsonObject) always returns InternalYamlMap by construction
    return fromJsonElement(jsonElement) as InternalYamlMap
  }
}
