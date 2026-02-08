package com.thorg.core.dev_only.debug

import com.asgard.AsgardEnvironment
import com.asgard.core.file.directory
import com.asgard.core.util.time.currentMillis
import com.asgardjvm.core.AsgardJson
import com.fasterxml.jackson.databind.node.NumericNode
import com.fasterxml.jackson.databind.node.ObjectNode

class DebugFileImpl : DebugFile {
  override val file = directory(AsgardEnvironment.Companion.filePathRoots.tmpDirRoot).resolve("thorg-debug-file.jsonl")

  override fun clear() {
    file.writeText("")
  }

  override fun append(obj: Any) {
    appendJson(AsgardJson.Companion.toJson(obj))
  }

  override fun append(
    name: String,
    value: Any,
  ) {
    appendJson("{\"name\":${AsgardJson.Companion.toJson(name)}, \"value\":${AsgardJson.Companion.toJson(value)}}")
  }

  fun appendJson(json: String) {
    val jsonAsTree = AsgardJson.Companion.OBJECT_MAPPER.readTree(json) as ObjectNode

    jsonAsTree.set<NumericNode>(
      "debug_stamp",
      AsgardJson.Companion.OBJECT_MAPPER.nodeFactory
        .numberNode(currentMillis()),
    )

    file.appendText(jsonAsTree.toString(), asNewLine = true, createParentDirectories = true)
  }
}

private var _debugFile: DebugFile? = null

fun debugFile(): DebugFile {
  if (_debugFile == null) {
    _debugFile = DebugFileImpl()
  }

  return _debugFile!!
}
