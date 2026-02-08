package com.asgard.core.serialization.yaml

import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlElement

/**
 * Current improvement over Map<YamlElement, YamlElement> with this interface
 * is that this interface will carry the originating file. Hence,
 * be able to throw more meaningful exception messages.*/
interface YamlFile {
  val file: File

  /** Retrieves the YAML element at the specified path, throwing an exception if not found. */
  fun getOrThrow(vararg path: String): InternalYamlElement
}
