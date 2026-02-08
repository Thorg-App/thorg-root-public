package com.asgard.core.file.impl

import com.asgard.core.file.FilePath
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Serializer to convert FilePath to/from a regular string.
 */
object FilePathAsStringSerializer : KSerializer<FilePath> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("FilePath", PrimitiveKind.STRING)

  override fun serialize(
    encoder: Encoder,
    value: FilePath,
  ) {
    encoder.encodeString(value.absoluteNormalizedPathStr)
  }

  override fun deserialize(decoder: Decoder): FilePath = filePath(decoder.decodeString())
}
