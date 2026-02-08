package com.asgard.core.serialization.yaml

import kotlinx.serialization.Serializable

/** Defines the internal representation of YAML elements, decoupling from the underlying library. */
@Serializable(with = InternalYamlElementSerializer::class)
sealed interface InternalYamlElement

/**
 * Represents a YAML map (key-value pairs).
 *
 * **Order preservation**: Iteration order of [value] matches the original YAML key order.
 * Callers MUST use order-preserving Map implementations (e.g., [LinkedHashMap] via [linkedMapOf]).
 */
@Serializable(with = InternalYamlMapSerializer::class)
data class InternalYamlMap(
  val value: Map<InternalYamlElement, InternalYamlElement>,
) : InternalYamlElement

/** Represents a YAML list (sequence of elements). */
@Serializable(with = InternalYamlElementSerializer::class)
data class InternalYamlList(
  val value: List<InternalYamlElement>,
) : InternalYamlElement

/** Class representing YAML literal value. Can be numbers, booleans and strings. */
@Serializable(with = InternalYamlElementSerializer::class)
data class InternalYamlLiteral(
  val value: String,
) : InternalYamlElement {
  constructor(value: Long) : this(value.toString())
  constructor(value: Boolean) : this(value.toString())
}

/** Represents a YAML null value. */
@Serializable(with = InternalYamlElementSerializer::class)
data object InternalYamlNull : InternalYamlElement
