package com.asgard.core.serialization.yaml

/**
 * Converts SnakeYAML's parsed output (Any?) to InternalYamlElement.
 *
 * SnakeYAML's load() returns:
 * - LinkedHashMap<String, Any?> for maps
 * - ArrayList<Any?> for lists
 * - String, Int, Long, Double, Boolean for primitives
 * - null for null values
 */
internal fun Any?.toInternalYamlElement(): InternalYamlElement =
  when (this) {
    null -> {
      InternalYamlNull
    }

    is Map<*, *> -> {
      InternalYamlMap(
        // buildMap {} uses LinkedHashMap internally (Kotlin stdlib guarantee),
        // preserving insertion order. See: https://kotlinlang.org/api/latest/jvm/stdlib/kotlin.collections/build-map.html
        buildMap {
          this@toInternalYamlElement.entries.forEach { (k, v) ->
            put(InternalYamlLiteral(k.toString()), v.toInternalYamlElement())
          }
        },
      )
    }

    is List<*> -> {
      InternalYamlList(this.map { it.toInternalYamlElement() })
    }

    is Boolean -> {
      InternalYamlLiteral(this)
    }

    is Number -> {
      InternalYamlLiteral(this.toString())
    }

    else -> {
      InternalYamlLiteral(this.toString())
    }
  }

/**
 * Converts InternalYamlElement to a structure suitable for SnakeYAML's dump().
 * Returns Map<String, Any?>, List<Any?>, or primitive values.
 *
 * For literals, attempts to preserve numeric types so SnakeYAML writes them unquoted.
 */
internal fun InternalYamlElement.toSnakeYamlElement(): Any? =
  when (this) {
    is InternalYamlMap -> {
      // buildMap {} uses LinkedHashMap internally, preserving insertion order
      buildMap {
        this@toSnakeYamlElement.value.entries.forEach { (k, v) ->
          val key = (k as? InternalYamlLiteral)?.value ?: k.toString()
          put(key, v.toSnakeYamlElement())
        }
      }
    }

    is InternalYamlList -> {
      this.value.map { it.toSnakeYamlElement() }
    }

    is InternalYamlNull -> {
      null
    }

    is InternalYamlLiteral -> {
      convertLiteralToSnakeYamlValue(this.value)
    }
  }

/**
 * Converts a string literal to the appropriate type for SnakeYAML serialization.
 * Numbers are converted back to numeric types so they serialize without quotes.
 * Booleans are converted to Boolean type.
 * Empty strings and other values remain as strings.
 */
private fun convertLiteralToSnakeYamlValue(value: String): Any {
  // Handle booleans
  if (value == "true") return true
  if (value == "false") return false

  // Handle empty string - must stay as string
  if (value.isEmpty()) return value

  // Try to parse as Long first (covers most integer cases including timestamps)
  value.toLongOrNull()?.let { return it }

  // Try to parse as Double for floating point
  value.toDoubleOrNull()?.let { return it }

  // Default: keep as string
  return value
}
