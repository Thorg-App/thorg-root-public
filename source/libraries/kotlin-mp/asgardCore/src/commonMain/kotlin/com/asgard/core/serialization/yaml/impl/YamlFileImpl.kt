package com.asgard.core.serialization.yaml.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.YamlException
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlFile

class YamlFileImpl(
  override val file: File,
  private val internalYamlMap: InternalYamlMap,
) : YamlFile {
  override fun getOrThrow(vararg path: String): InternalYamlElement {
    var currentElement: InternalYamlElement = internalYamlMap

    var count = 0

    for (key in path) {
      count++

      if (currentElement !is InternalYamlMap) {
        throw YamlException(
          MessageWithValues(
            "Expected a map at intermediate path level, but found ${currentElement::class.simpleName}",
            Val(path.take(count).toList(), ValType.PATH_IN_YAML),
            Val(file, ValType.FILE),
          ),
        )
      }

      val nextLevel =
        currentElement.value[InternalYamlLiteral(key)]
          ?: throw didNotFindPathException(path)

      if (count == path.size) {
        return nextLevel
      }

      currentElement = nextLevel
    }
    throw didNotFindPathException(path)
  }

  private fun didNotFindPathException(path: Array<out String>) =
    YamlException(
      MessageWithValues(
        "Did not find path in yaml file",
        Val(path.toList(), ValType.PATH_IN_YAML),
        Val(file, ValType.FILE),
      ),
    )
}
