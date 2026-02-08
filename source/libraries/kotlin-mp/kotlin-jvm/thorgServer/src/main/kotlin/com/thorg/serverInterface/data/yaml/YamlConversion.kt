package com.thorg.serverInterface.data.yaml

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.InternalYamlNull

/**
 * Converts InternalYaml structures to Serdeable YAML types that can be serialized by Micronaut.
 *
 * TODO: Add unit tests.
 */
@LLMAssisted
object YamlConversion {
  fun toSerdeableYamlMap(yamlMap: InternalYamlMap): SerdeableYamlMap =
    SerdeableYamlMap(
      yamlMap.value.entries.associate { (key, value) ->
        when (key) {
          is InternalYamlLiteral -> key.value to toSerdeableYamlValue(value)
          else -> throw IllegalArgumentException("Map key must be a literal: $key")
        }
      },
    )

  private fun toSerdeableYamlValue(element: InternalYamlElement): SerdeableYamlValue =
    when (element) {
      is InternalYamlLiteral -> convertLiteralValue(element.value)
      is InternalYamlMap -> SerdeableYamlValue.Map(toSerdeableYamlMap(element))
      is InternalYamlList -> SerdeableYamlValue.List(element.value.map { toSerdeableYamlValue(it) })
      is InternalYamlNull -> SerdeableYamlValue.Null
    }

  private fun convertLiteralValue(value: String): SerdeableYamlValue =
    when {
      value.equals("true", ignoreCase = true) -> SerdeableYamlValue.Boolean(true)
      value.equals("false", ignoreCase = true) -> SerdeableYamlValue.Boolean(false)
      value.toDoubleOrNull() != null -> SerdeableYamlValue.Number(value.toDouble())
      else -> SerdeableYamlValue.Literal(value)
    }
}
