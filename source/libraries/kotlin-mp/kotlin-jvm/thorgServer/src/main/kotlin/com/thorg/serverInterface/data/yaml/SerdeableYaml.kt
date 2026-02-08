package com.thorg.serverInterface.data.yaml

import io.micronaut.serde.annotation.Serdeable

/**
 * A Micronaut-serializable representation of a YAML map.
 * This class provides type-safe access to YAML data structures while ensuring they can be
 * properly serialized by Micronaut.
 */
@Serdeable
data class SerdeableYamlMap(
  val value: Map<String, SerdeableYamlValue>,
) {
  companion object {
    fun empty(): SerdeableYamlMap = SerdeableYamlMap(emptyMap())
  }
}

/**
 * Represents a YAML value that can be serialized by Micronaut.
 * This sealed interface ensures type safety while handling YAML's different value types.
 */
@Serdeable
sealed interface SerdeableYamlValue {
  @Serdeable
  data class Literal(
    val value: String,
  ) : SerdeableYamlValue

  @Serdeable
  data class Number(
    val value: Double,
  ) : SerdeableYamlValue

  @Serdeable
  data class Boolean(
    val value: kotlin.Boolean,
  ) : SerdeableYamlValue

  @Serdeable
  data class Map(
    val value: SerdeableYamlMap,
  ) : SerdeableYamlValue

  @Serdeable
  data class List(
    val value: kotlin.collections.List<SerdeableYamlValue>,
  ) : SerdeableYamlValue

  @Serdeable
  data object Null : SerdeableYamlValue
}
