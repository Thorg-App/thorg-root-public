package com.asgard.testTools.threading

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.threading.impl.AsgardHammerImpl

/**
 * [AsgardHammer](thorg://notes/jd1ajxpah4jxomuhang81mr)
 *
 * AsgardHammer: Testing utility for hammering on your code in multithreaded fashion.
 *
 * Use [AsgardHammer.standard] to get standard instance of this interface
 * implementation.
 *
 * ### Available functions
 * - [executeInParallel].
 *
 * ### Drawing to remember this by
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣠⠞⢁⣴⣦⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⡠⠊⢀⣴⣿⣿⣿⣿⣦⡀⠀⠀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠎⢀⣴⣿⣿⣿⣿⣿⣿⣿⣿⣦⡀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢴⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣦⡀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⢿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣦⡀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⢿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠟⢁⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⠘⢦⡀⠙⢿⣿⣿⣿⣿⣿⣿⠟⠁⡴⠋⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠐⠛⠓⠀⠉⠀⠀⠙⢿⣿⣿⠟⠁⡠⠊⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠐⠛⠛⠛⠁⠀⠀⠀⠀⠀⠀⠙⠁⠐⠊⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⠀⠀⣠⣶⣶⣶⡖⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠀⠀⢀⠀⢤⣤⡤⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⢰⣦⡈⠳⠄⠉⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
 * ⠀⠀⠈⠻⠿⠆⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀
 *
 * ### Naming: AsgardHammer
 * Naming is inspired by Thor's Hammer (Mjölnir) but did not want to call it ThorsHammer
 * as it could very easily be misheard as "Thorg's Hammer". And didn't want to call it
 * "Mjolnir" as that would be digressing too far into the fun of naming things. So
 * think of Thor's Hammer as Hammer of Asgard and arrive at [AsgardHammer].
 * ⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀*/
@AnchorPoint("anchor_point.P86e20qOX3lQGMLE377mA1Zt")
interface AsgardHammer {
  /** AVOID using this and instead use [executeInParallel] that executes function
   *  multiple times on each of the co-routines. */
  suspend fun executeInParallelOnce(
    howMany: Int,
    hammerFunc: suspend (Int) -> Unit,
  ) = executeInParallel(
    howManyCoroutines = howMany,
    iterationsPerCoroutine = 1,
    hammerFunc = { index ->
      hammerFunc(index)
    },
  )

  /**
   * Executes a test function multiple times in parallel to stress-test
   * code for concurrency issues.
   *
   * Launches the specified number of coroutines and releases them simultaneously to maximize
   * parallel execution, creating a "hammering" effect useful for detecting race conditions
   * and thread-safety issues.
   *
   * @param howManyCoroutines Number of parallel executions to perform. Note it the value
   * should be under [MAX_VALUE_FOR_HOW_MANY_IN_SIMPLE_HAMMER] as will be creating
   * this many individual co-routines.
   * @param iterationsPerCoroutine Number of times each coroutine should execute
   *                               the test function.
   * @param hammerFunc Function to execute in parallel, receives an index (0 to howMany-1).
   *
   * @sample
   * ```kotlin
   * hammer.executeInParallel(howMany = 1000) { index ->
   *     // This code runs 1000 times each getting its own co-routine instance.
   *     sharedResource.update()
   * }
   */
  suspend fun executeInParallel(
    howManyCoroutines: Int,
    iterationsPerCoroutine: Int,
    hammerFunc: suspend (Int) -> Unit,
  )

  companion object {
    const val MAX_VALUE_FOR_HOW_MANY_IN_SIMPLE_HAMMER = 100000

    fun standard(): AsgardHammer = AsgardHammerFactory.createHammer()
  }
}

object AsgardHammerFactory {
  fun createHammer(): AsgardHammer = AsgardHammerImpl()
}
