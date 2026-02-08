package com.benchmark.os.process

import com.asgard.testTools.benchmarker.BenchMarkerJVM

suspend fun main(args: Array<String>) {
  BenchMarkerJVM
    .benchMark {
      ProcessHandle.current().pid()
    }.printFormattedTable()
}
