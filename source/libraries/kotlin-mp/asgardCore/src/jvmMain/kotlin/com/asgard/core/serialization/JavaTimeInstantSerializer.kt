package com.asgard.core.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant

/**
 * Serializer for java.time.Instant.
 * Serializes Instant as ISO-8601 string (e.g., "2024-01-01T00:00:00Z").
 *
 * This handles the JVM java.time.Instant class.
 * For kotlin.time.Instant, see [[KotlinTimeInstantSerializer]].
 */
object JavaTimeInstantSerializer : KSerializer<Instant> {
  override val descriptor: SerialDescriptor =
    PrimitiveSerialDescriptor("java.time.Instant", PrimitiveKind.STRING)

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
