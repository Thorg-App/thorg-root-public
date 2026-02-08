package com.benchmark.kotlin.threading

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking

suspend fun main(args: Array<String>) {
  runBlocking {
    println("Benchmarking async/await cost vs direct function calls...")

    val numberOfIterations = 10000

    BenchMarkerJVM
      .benchMark(
        iterations = numberOfIterations,
        description = "Direct function call (baseline)",
      ) {
        emptyFunction()
      }.printFormattedTable()

    BenchMarkerJVM
      .benchMark(
        iterations = numberOfIterations,
        description = "Async/await function call",
      ) {
        val deferred = async { emptyFunction() }

        deferred.await()
      }.printFormattedTable()

    BenchMarkerJVM
      .benchMark(
        iterations = numberOfIterations,
        description = "Async/await suspend function call",
      ) {
        val deferred = async { suspendEmptyFunction() }
        deferred.await()
      }.printFormattedTable()
  }
}

private fun emptyFunction() {
}

private suspend fun suspendEmptyFunction() {
}
