package com.thorg.devCli.internal.util.extensions

import com.asgard.core.file.File
import com.asgardjvm.core.AsgardJson
import com.fasterxml.jackson.databind.node.ObjectNode

fun <T : Any> File.readJson(valueType: Class<T>): T = AsgardJson.fromJson(this.readText(), valueType)

fun File.readAsJsonObjectNode(): ObjectNode = AsgardJson.readAsJsonObjectNode(this.readText())
