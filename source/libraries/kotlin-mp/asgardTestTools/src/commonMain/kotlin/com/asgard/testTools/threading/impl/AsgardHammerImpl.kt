package com.asgard.testTools.threading.impl

import com.asgard.core.threading.coordination.CountDownLatch
import com.asgard.testTools.threading.AsgardHammer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Use [com.asgard.testTools.threading.AsgardHammerFactory] to get
 * instance of this class. */
class AsgardHammerImpl : AsgardHammer {
  override suspend fun executeInParallel(
    howManyCoroutines: Int,
    iterationsPerCoroutine: Int,
    hammerFunc: suspend (Int) -> Unit,
  ) {
    require(howManyCoroutines >= 0) { "howMany must be non-negative, but was $howManyCoroutines" }
    require(howManyCoroutines <= AsgardHammer.MAX_VALUE_FOR_HOW_MANY_IN_SIMPLE_HAMMER) {
      "howMany must not exceed ${AsgardHammer.MAX_VALUE_FOR_HOW_MANY_IN_SIMPLE_HAMMER} to prevent resource exhaustion, but was $howManyCoroutines"
    }

    // We will use this latch to get allow all the hammering jobs to get to starting line
    // at the same time. Meaning so that the launched jobs have a chance to 'launch'
    // the co-routine get into the position to start hammering within the co-routine.
    // We will then let all the jobs go at the same time.
    //
    // This is the check in latch where each started co-routine will punch in its ticket
    // that it's ready to go, and we will monitor and wait until the ticket count reaches
    // 0 which means all the jobs are ready to go.
    val isReadyToHammerLatch = CountDownLatch(howManyCoroutines)

    // Each co-routine will wait on this latch after punching in its ticket that it's
    // ready to go. This is the gating latch right before the real hammering work starts
    // it will allow us to release the co-routines at about the same time.
    val greenLightToStartTheRaceLatch = CompletableDeferred<Boolean>()

    // coroutineScope is going to wait for all child co-routines to finish, so we
    // do not need to collect the jobs or wait for the jobs that are launched.
    coroutineScope {
      repeat(howManyCoroutines) { index ->
        launch(Dispatchers.Default) {
          // Here we punch in the ticket saying we this instance of co-routine is ready to go.
          isReadyToHammerLatch.countDown()
          // Then we go into waiting phase waiting for all the jobs to be released.
          greenLightToStartTheRaceLatch.await()

          repeat(iterationsPerCoroutine) {
            hammerFunc(index)
          }
        }
      }

      // On the calling thread we will now wait for all the co-routines to tell us that
      // they have completed the 'launch' portion, and they are ready to go.
      //
      // /500 is picked by guesstimate I didn't do benchmarking on this.
      isReadyToHammerLatch.await(
        timeout =
          (howManyCoroutines / 500)
            .seconds
            .coerceAtLeast(2.seconds)
            .coerceAtMost(30.seconds),
      )

      // FINALLY: Let all the jobs go at **once**, to maximize the hammering effect.
      //
      // Note in reality the parallelization will be limited by 2 main factors:
      // - Dispatchers.IO has X amount of Threads.
      // - Your Hardware has Y amount of CPU cores that can run threads in parallel.
      //
      // But if we set howMany to be larger than CPU amount of cores this hammer
      // approach is going to give you quite a good testing run.
      greenLightToStartTheRaceLatch.complete(true)
    }
  }
}
