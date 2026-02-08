package com.benchmark.envVariables

import com.asgard.core.util.env
import com.asgard.testTools.benchmarker.BenchMarkerJVM

suspend fun main(args: Array<String>) {
  BenchMarkerJVM
    .benchMark {
      env("THORG_ROOT")
    }.printFormattedTable()
}

class GetEnvVariableBenchmarkMain
