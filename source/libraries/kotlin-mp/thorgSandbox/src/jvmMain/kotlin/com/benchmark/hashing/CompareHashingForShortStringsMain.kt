package com.benchmark.hashing

import com.asgard.core.util.hash.murmur3.toMurmur3Hash128Bit
import com.asgard.core.util.hash.toSha256
import com.asgard.testTools.benchmarker.BenchMarkerJVM

suspend fun main(args: Array<String>) {
  val someStringAlikeNoteName =
    "a62d4bcdc - (41 minutes ago) [2025-06-30T15-41-53PDT] Modified files: StubNoteImpl.kt"

  val numberOfTimes = 10000

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "sha256 for short string",
    ) {
      someStringAlikeNoteName.toSha256()
    }.printFormattedTable()

  BenchMarkerJVM
    .benchMark(
      iterations = numberOfTimes,
      description = "murmur3 for short string",
    ) {
      someStringAlikeNoteName.toMurmur3Hash128Bit()
    }.printFormattedTable()
}
