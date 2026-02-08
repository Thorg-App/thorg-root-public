package com.benchmark.kernel

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.thorg.core.index.searchIndex.impl.FullIndexNoteOsUpdatedReaderImpl
import com.thorg.core.sandboxThorg.getKernelForSandbox

suspend fun main(args: Array<String>) {
  val kernel = getKernelForSandbox()

  require(
    kernel.workspace().notes().size > 6000,
  ) {
    "This benchmark requires a workspace with more than 6000 notes to be meaningful."
  }

  val workspaceDir = kernel.workspace().directoryWorkspace

  BenchMarkerJVM
    .benchMark(
      iterations = 30,
      description = "Reading index with [${kernel.workspace().notes().size}] notes. Note the notes by now could be cached in memory.",
    ) {
      val readAll = FullIndexNoteOsUpdatedReaderImpl().readAll(workspaceDir.thorg.tmp.luceneIndexDir)
    }.printFormattedTable()
}
