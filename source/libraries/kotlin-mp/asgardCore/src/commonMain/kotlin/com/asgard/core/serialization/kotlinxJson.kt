@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.serialization

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual

/**
 * Platform-specific serializers module.
 * Implemented in each platform's source set to provide platform-specific serializers.
 */
expect fun platformSerializersModule(): SerializersModule

/**
 * Prefer to use [[AsgardJson]] instead fo clarity of ownership.
 *
 * May not play nice with expect classes more info in
 *
 * [Kotlinx Serializable Doesnt like Expect Classes](thorg://notes/655fjwnyzadwu0x1t0djah1).
 *
 * For thorg-core interfaces and serialization look at
 * [JsonUtil](thorg://notes/xmlcc08qx80uk917s7r2azk) */
@OptIn(ExperimentalSerializationApi::class)
val kotlinxJsonSerializer =
  kotlinx.serialization.json.Json {
    /**
     * Makes it so we don't serialize Null values.
     * */
    encodeDefaults = false
    explicitNulls = false

    // Register custom serializers for types used with @Contextual
    serializersModule =
      SerializersModule {
        // Common serializers
        contextual(KotlinTimeInstantSerializer)

        // Include platform-specific serializers
        include(platformSerializersModule())
      }
  }

/** Prefer to use this than [[kotlinxJsonSerializer]] as this is more clear that we own it. */
class AsgardJson {
  companion object {
    fun <T> toJson(
      serializer: SerializationStrategy<T>,
      value: T,
    ): String = kotlinxJsonSerializer.encodeToString(serializer, value)

    fun <T> toJsonElement(
      serializer: SerializationStrategy<T>,
      value: T,
    ): JsonElement = kotlinxJsonSerializer.encodeToJsonElement(serializer, value)

    fun <T> fromJson(
      deserializer: DeserializationStrategy<T>,
      json: String,
    ): T = kotlinxJsonSerializer.decodeFromString(deserializer, json)
  }
}
