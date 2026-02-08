package com.asgard.testTools.threading

import com.asgard.core.util.time.currentMillis

/**
 * Why: delay can easily delay more than the desired amount while this is
 * going to give us much tighter delays.
 *
 * Although [kotlinx.coroutines.delay] is decently good through benchmark
 * test
 * ```
 * suspend fun main(args: Array<String>) {
 *   BenchMarkerJVM.benchMark(description = "kotlin delay") {
 *     delay(1)
 *   }.printFormattedTable()
 *
 *   BenchMarkerJVM.benchMark(description = "JVM Thread.sleep") {
 *     Thread.sleep(1)
 *   }.printFormattedTable()
 * }
 * ```
 * Hence, this method is likely NOT needed for MOST tests.
 * */
fun spinDelay(millis: Long) {
  // Eg. 1000
  val start = currentMillis()
  // Eg 1000 + 1 = 1001
  val target = start + millis

  // At 1000 < 1001: true -> loop
  // At 1001 < 1001: false -> exit
  while (currentMillis() < target) {
    // Busy-wait loop
  }
}
