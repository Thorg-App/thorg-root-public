package com.asgard.core.serialization.yaml

import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlMap

interface YamlMapper {
  /** Converts an internal YAML map representation to a YAML string. */
  fun toYamlString(obj: InternalYamlMap): String

  /** Converts a YAML string into an internal YAML map representation. */
  fun fromYamlString(yaml: String): InternalYamlMap

  fun fromYamlFile(file: File): YamlFile
}

expect fun yamlMapper(): YamlMapper
