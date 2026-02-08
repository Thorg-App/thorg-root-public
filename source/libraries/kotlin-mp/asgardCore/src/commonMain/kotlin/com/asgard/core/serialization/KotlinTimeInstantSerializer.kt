@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.time.Instant

/**
 * Serializer for kotlin.time.Instant.
 * Serializes Instant as ISO-8601 string (e.g., "1970-01-01T00:12:00Z").
 */
object KotlinTimeInstantSerializer : KSerializer<Instant> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("kotlin.time.Instant", PrimitiveKind.STRING)

  override fun serialize(
    encoder: Encoder,
    value: Instant,
  ) {
    encoder.encodeString(value.toString())
  }

  override fun deserialize(decoder: Decoder): Instant {
    val isoString = decoder.decodeString()
    return Instant.parse(isoString)
  }
}
