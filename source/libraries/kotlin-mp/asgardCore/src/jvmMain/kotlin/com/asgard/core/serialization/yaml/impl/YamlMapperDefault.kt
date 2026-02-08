package com.asgard.core.serialization.yaml.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.DeserializationException
import com.asgard.core.exception.surface.SerializationException
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlFile
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.serialization.yaml.toInternalYamlElement
import com.asgard.core.serialization.yaml.toSnakeYamlElement
import kotlinx.coroutines.CancellationException
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.Yaml

/** Shared DumperOptions - immutable after creation, safe to share across threads. */
private val sharedDumperOptions =
  DumperOptions().apply {
    defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
    isPrettyFlow = true
  }

/** Creates a new Yaml instance. Must be called per operation for thread safety. */
private fun createSnakeYaml(): Yaml = Yaml(sharedDumperOptions)

/**
 * YamlMapper implementation using SnakeYAML.
 *
 * Switched from yamlkt to SnakeYAML to properly handle YAML values
 * containing colons (e.g., git URLs like git@github.com:user/repo.git).
 *
 * Note: SnakeYAML's Yaml class is NOT thread-safe. Each method creates
 * a new Yaml instance to ensure thread-safety in concurrent environments.
 *
 * @param yamlFactory Factory function to create Yaml instances. Defaults to creating
 *                    new instances per call for thread safety. Can be overridden for testing.
 */
class YamlMapperDefault(
  private val yamlFactory: () -> Yaml = { createSnakeYaml() },
) : YamlMapper {
  override fun toYamlString(obj: InternalYamlMap): String {
    try {
      // Convert internal map to SnakeYAML structure before dumping
      val snakeYamlMap = obj.toSnakeYamlElement()

      // Create new Yaml instance for thread safety
      // Trim trailing newline - SnakeYAML adds one, but callers may add their own
      return yamlFactory().dump(snakeYamlMap).trimEnd('\n', '\r')
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw SerializationException("Failed to convert object to YAML", e)
    }
  }

  override fun fromYamlString(yaml: String): InternalYamlMap {
    try {
      // Create new Yaml instance for thread safety
      val snakeYamlResult = yamlFactory().load<Any>(yaml)

      val internalElement = snakeYamlResult.toInternalYamlElement()

      if (internalElement is InternalYamlMap) {
        return internalElement
      } else {
        val validationErrorMessage = "Expected YAML root to be a map, but was ${internalElement::class.simpleName}"

        throw DeserializationException(
          message = validationErrorMessage,
          cause = IllegalArgumentException(validationErrorMessage),
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (e is DeserializationException) throw e
      throw DeserializationException("Failed to convert YAML to object", e)
    }
  }

  override fun fromYamlFile(file: File): YamlFile {
    try {
      return YamlFileImpl(file, fromYamlString(file.readText()))
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw DeserializationException(
        "Failed to parse file to YAML.",
        exc,
        Val(file, ValType.FILE),
      )
    }
  }
}
