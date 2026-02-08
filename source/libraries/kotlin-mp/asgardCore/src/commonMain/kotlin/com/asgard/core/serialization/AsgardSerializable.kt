package com.asgard.core.serialization

/**
 * Marker interface for classes that can be serialized as JSON.
 *
 * Also see [[AsgardCompactSerializable]]
 */
interface AsgardSerializable : AsgardDebugStateDumpable {
  /**
   * Returns a JSON representation of the implementing class.
   *
   * ### Implement using the following:
   * ```
   *    override fun toJson(): String = AsgardJson.toJson(serializer(), this)
   * ```
   */
  fun toJson(): String

  /**
   * Anything that is [[AsgardSerializable]] is automatically AsgardDebugStateDumpable.
   *
   * As [[AsgardDebugStateDumpable]] requires just partial serialization to JSON for debuggin
   * while [[AsgardSerializable]] requires full serialization to JSON.
   */
  override suspend fun dumpDebugStateAsJson(): String = toJson()
}
