package com.asgard.core.threading

import com.asgard.core.threading.collections.MutableSynchronizedMap
import com.asgard.core.threading.parallel.runInParallelRethrowsFirstException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isLoadTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlin.time.Duration.Companion.seconds

/** Note this test right now only sanity tests [[com.asgard.core.threading.collections.MutableSynchronizedMap.put]] method
 *  Hence, for other methods make sure proper locking is used. */
@OptIn(ExperimentalKotest::class)
class MutableSynchronizedMapLoadTest :
  AsgardDescribeSpec({

    describe("MutableSynchronizedMap concurrent put operation using ParallelExecutor")
      .config(isLoadTestEnabled()) {
        it("should handle concurrent puts from multiple threads correctly") {
          val map = MutableSynchronizedMap<Int, Int>()
          val numberOfThreads = 5
          val elementsPerThread = 3000
          val totalElements = numberOfThreads * elementsPerThread

          val tasks =
            (0 until numberOfThreads).map { threadId ->
              suspend {
                val start = threadId * elementsPerThread
                val end = start + elementsPerThread
                for (i in start until end) {
                  map.put(i, i)
                }
              }
            }

          // Run tasks in parallel using ParallelExecutor
          tasks.runInParallelRethrowsFirstException(
            timeout = 10.seconds,
            dispatcher = Dispatchers.Default,
          )

          // Verify all elements are in the map
          map.size() shouldBe totalElements
        }
      }
  })
