package com.asgard.core.serialization

import kotlinx.serialization.json.JsonElement

/**
 * Interface for classes that can be serialized directly to a [JsonElement].
 *
 * Use this when you need a [JsonElement] rather than a JSON string.
 * For string serialization, see [AsgardSerializable].
 */
interface AsgardJsonElementSerializable {
  /**
   * Returns a [JsonElement] representation of the implementing class.
   *
   * ### Implement using the following:
   * ```
   *    override fun toJsonElement(): JsonElement = AsgardJson.toJsonElement(serializer(), this)
   * ```
   */
  fun toJsonElement(): JsonElement
}
