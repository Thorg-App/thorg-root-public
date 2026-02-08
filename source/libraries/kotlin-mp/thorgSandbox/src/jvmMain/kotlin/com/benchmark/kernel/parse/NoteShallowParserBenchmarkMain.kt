package com.benchmark.kernel.parse

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.thorg.core.sandboxThorg.getKernelForSandbox

private class NoteShallowParserBenchmarkMain

/** [Benchmarking Shallow Note Parsing - 2025](thorg://notes/gr1ret25ijlx4tei9zunqfk) */
@AnchorPoint("anchor_point.O8URR659aqQUqQoEMYmlCktW")
suspend fun main(args: Array<String>) {
  val kernel = getKernelForSandbox()

  val parser = kernel.internalObjects().noteShallowParserL2

  val noteCount =
    kernel
      .vaults()
      .map { vault ->
        vault.noteCandidateFiles()
      }.flatten()
      .size

  BenchMarkerJVM
    .benchMark(
      iterations = 100,
      description = "Dispatchers.Default coroutine with $noteCount notes",
    ) {
      kernel.vaults().forEach { vault ->
        parser.shallowParse(vault, vault.noteCandidateFiles())
      }
    }.printFormattedTable()

  kernel.close()
}
