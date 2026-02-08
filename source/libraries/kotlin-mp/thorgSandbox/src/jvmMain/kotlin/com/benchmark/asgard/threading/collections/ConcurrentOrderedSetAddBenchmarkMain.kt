@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.benchmark.asgard.threading.collections

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.threading.collections.ConcurrentOrderedSet
import com.asgard.core.threading.collections.concurrentOrderedSet
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import kotlin.time.Clock
import kotlin.time.Instant

private class ConcurrentOrderedSetAddBenchmarkMain

/**
 * [concurrentOrderedSet benchmark-add](thorg://notes/f4gnqe3n04utystm1el3vbr)
 * */
@AnchorPoint("anchor_point.VacFaThsSE8vl2ITrWf9qdbz")
suspend fun main(args: Array<String>) {
  val concurrentOrderedSet = concurrentOrderedSet(naturalOrder<Instant>())

  benchmark(1000, concurrentOrderedSet)
  benchmark(10000, concurrentOrderedSet)
  benchmark(100000, concurrentOrderedSet)
}

private suspend fun benchmark(
  howMany: Int,
  concurrentOrderedSet: ConcurrentOrderedSet<Instant>,
) {
  repeat(howMany) {
    concurrentOrderedSet.add(Instant.fromEpochMilliseconds(it.toLong()))
  }

  BenchMarkerJVM
    .benchMark(
      iterations = 10000,
      description = "Add & Remove to ConcurrentOrderedSet with [$howMany] elements",
    ) {
      val element = Clock.System.now()
      concurrentOrderedSet.add(element)
      concurrentOrderedSet.remove(element)
    }.printFormattedTable()
}
