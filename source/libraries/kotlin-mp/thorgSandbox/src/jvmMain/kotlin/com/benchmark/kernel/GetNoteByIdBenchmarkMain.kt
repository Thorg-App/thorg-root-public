package com.benchmark.kernel

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.thorg.core.sandboxThorg.getKernelForSandbox

suspend fun main(args: Array<String>) {
  val kernel = getKernelForSandbox()

  val noteIdIndex = kernel.workspace().noteIdIndex
  val map = noteIdIndex.toMap()

  val numberOfTimes = 1_000_000
  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "noteIdIndex.getById() (suspend call)",
    ) {
      noteIdIndex.getById("8ibs0piy6rnlh33tewcgoby")
    }.printFormattedTable()

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "map.get() (cached map non suspend call)",
    ) {
      map.get("8ibs0piy6rnlh33tewcgoby")
    }.printFormattedTable()

  kernel.close()
}
