package com.asgard.core.serialization.yaml

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Serializes [InternalYamlElement] to/from natural JSON form (YAML-to-JSON style).
 *
 * Mapping:
 * - [InternalYamlMap] -> JSON object with string keys
 * - [InternalYamlList] -> JSON array
 * - [InternalYamlLiteral] -> typed JSON primitive (Long, Double, Boolean, or String)
 * - [InternalYamlNull] -> JSON null
 *
 * Works only with JSON format ([JsonEncoder]/[JsonDecoder]).
 */
object InternalYamlElementSerializer : KSerializer<InternalYamlElement> {

  override val descriptor: SerialDescriptor =
    buildClassSerialDescriptor("com.asgard.core.serialization.yaml.InternalYamlElement")

  override fun serialize(encoder: Encoder, value: InternalYamlElement) {
    val jsonEncoder = encoder.requireJsonEncoder("InternalYamlElementSerializer")
    jsonEncoder.encodeJsonElement(toJsonElement(value))
  }

  override fun deserialize(decoder: Decoder): InternalYamlElement {
    val jsonDecoder = decoder.requireJsonDecoder("InternalYamlElementSerializer")
    return fromJsonElement(jsonDecoder.decodeJsonElement())
  }
}

/** Requires that the [Encoder] is a [JsonEncoder], throwing [AsgardIllegalStateException] if not. */
internal fun Encoder.requireJsonEncoder(serializerName: String): JsonEncoder =
  this as? JsonEncoder
    ?: throw AsgardIllegalStateException(
      "$serializerName only supports JSON format",
      Val(this::class.simpleName ?: "unknown", ValType.CLASS),
    )

/** Requires that the [Decoder] is a [JsonDecoder], throwing [AsgardIllegalStateException] if not. */
internal fun Decoder.requireJsonDecoder(serializerName: String): JsonDecoder =
  this as? JsonDecoder
    ?: throw AsgardIllegalStateException(
      "$serializerName only supports JSON format",
      Val(this::class.simpleName ?: "unknown", ValType.CLASS),
    )

/** Converts an [InternalYamlElement] to a [JsonElement] in natural JSON form. */
internal fun toJsonElement(element: InternalYamlElement): JsonElement =
  when (element) {
    is InternalYamlNull -> JsonNull

    is InternalYamlLiteral -> literalToJsonPrimitive(element)

    is InternalYamlList -> JsonArray(element.value.map { toJsonElement(it) })

    is InternalYamlMap -> JsonObject(
      // buildMap {} uses LinkedHashMap internally, preserving insertion order
      buildMap {
        element.value.entries.forEach { (key, value) ->
          put(mapKeyToString(key), toJsonElement(value))
        }
      }
    )
  }

/**
 * Converts an [InternalYamlLiteral] to a typed [JsonPrimitive].
 *
 * Attempts type detection in order: Long, Double, Boolean, then falls back to String.
 */
private fun literalToJsonPrimitive(literal: InternalYamlLiteral): JsonPrimitive {
  val raw = literal.value

  raw.toLongOrNull()?.let { return JsonPrimitive(it) }
  // NaN/Infinity are valid Doubles but invalid in JSON; skip them so they serialize as strings.
  raw.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { return JsonPrimitive(it) }

  if (raw.equals("true", ignoreCase = true)) return JsonPrimitive(true)
  if (raw.equals("false", ignoreCase = true)) return JsonPrimitive(false)

  return JsonPrimitive(raw)
}

/** Converts a map key [InternalYamlElement] to its string representation. */
private fun mapKeyToString(key: InternalYamlElement): String =
  when (key) {
    is InternalYamlLiteral -> key.value
    is InternalYamlNull -> "null"
    is InternalYamlList -> throw AsgardIllegalStateException(
      "InternalYamlMap keys must be literals or null for JSON serialization, got list",
    )
    is InternalYamlMap -> throw AsgardIllegalStateException(
      "InternalYamlMap keys must be literals or null for JSON serialization, got map",
    )
  }

/**
 * Reconstructs an [InternalYamlElement] from a [JsonElement].
 *
 * This function is useful for converting JSON representations (e.g., from wire format)
 * back to [InternalYamlElement] for YAML-based operations.
 */
fun fromJsonElement(element: JsonElement): InternalYamlElement =
  when (element) {
    is JsonNull -> InternalYamlNull

    is JsonPrimitive -> jsonPrimitiveToLiteral(element)

    is JsonArray -> InternalYamlList(element.map { fromJsonElement(it) })

    is JsonObject -> InternalYamlMap(
      // buildMap {} uses LinkedHashMap internally, preserving insertion order
      buildMap {
        element.entries.forEach { (key, value) ->
          put(InternalYamlLiteral(key), fromJsonElement(value))
        }
      }
    )
  }

/**
 * Converts a [JsonPrimitive] back to [InternalYamlElement].
 *
 * Handles null primitives and stores all non-null values as their string representation
 * in [InternalYamlLiteral], preserving the original YAML convention.
 */
private fun jsonPrimitiveToLiteral(primitive: JsonPrimitive): InternalYamlElement {
  if (primitive is JsonNull) return InternalYamlNull

  // content gives the unquoted string representation for all primitive types
  return InternalYamlLiteral(primitive.content)
}
