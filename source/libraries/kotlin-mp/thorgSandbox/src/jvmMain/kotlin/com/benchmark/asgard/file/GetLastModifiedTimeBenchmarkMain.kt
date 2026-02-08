package com.benchmark.asgard.file

import com.asgard.core.file.directory
import com.asgard.core.file.file
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.env
import com.asgard.core.util.uuidFactory
import com.asgard.testTools.benchmarker.BenchMarkerJVM

suspend fun main(args: Array<String>) {
  val vault = directory(env("THORG_VAULT"))


  BenchMarkerJVM
    .benchMark {
      vault.listFiles().forEach { it.lastModifiedEpochMillis() }
    }.printFormattedTable()
}