package com.benchmark.asgard.file

import com.asgard.core.file.impl.filePath
import com.asgard.core.util.uuidFactory
import com.asgard.testTools.benchmarker.BenchMarkerJVM

suspend fun main(args: Array<String>) {
  BenchMarkerJVM
    .benchMark {
      val filePath = filePath("/tmp/some/deeper/path/of/Dirs/${uuidFactory().randomUUID()}")

      filePath.toDirectory().mkdirs()
    }.printFormattedTable()
}
