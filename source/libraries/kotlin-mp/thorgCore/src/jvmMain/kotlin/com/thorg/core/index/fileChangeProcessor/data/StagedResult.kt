package com.thorg.core.index.fileChangeProcessor.data

data class StagedResult(
  val toDeindex: List<StagedEntry>,
  val toIndex: List<StagedEntry>,
) {
  val size: Int get() = toDeindex.size + toIndex.size

  fun isEmpty() = toDeindex.isEmpty() && toIndex.isEmpty()

  fun size(): Long = toDeindex.size.toLong() + toIndex.size.toLong()

  fun all(): List<StagedEntry> = toDeindex + toIndex

  data class SplitResult(
    val toProcess: StagedResult,
    val toIgnoreDueToBeingOutOfVault: StagedResult,
  )
}
