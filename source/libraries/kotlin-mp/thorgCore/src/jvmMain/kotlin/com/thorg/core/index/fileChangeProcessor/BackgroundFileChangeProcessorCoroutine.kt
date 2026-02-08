package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.out.OutFactory
import com.asgard.core.out.toOutInput
import com.asgard.core.util.time.currentMillis
import com.thorg.core.data.InternalObjects
import com.thorg.core.index.fileChangeProcessor.data.StagedResult
import com.thorg.core.orchestration.config.ThorgConfigManager
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPoint.BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * [BackgroundFileChangeProcessorCoroutine](thorg://notes/8liiuki99t24x9q3w22tocg)/ap.8liiuki99t
 *
 * Responsible for reading the [[FileChangeStagingArea]] and performing the
 * updates to the index.
 *
 * Refer to [FileChangeEventListener](thorg://notes/s3g5ywpjjmvogvv2j8k7pe8)
 * */
class BackgroundFileChangeProcessorCoroutine private constructor(
  private val stagingArea: FileChangeStagingArea,
  private val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
  private val fileChangeEventProcessorL1: FileChangeEventProcessorL1,
  private val thorgConfigManager: ThorgConfigManager,
  outFactory: OutFactory,
  processorCoroutineScope: CoroutineScope,
  private val chaosSnail: ChaosSnail,
) {
  private val delayer = Delayer(thorgConfigManager)

  companion object {
    fun createStartedLooping(
      stagingArea: FileChangeStagingArea,
      fileChangeEventProcessorL1: FileChangeEventProcessorL1,
      thorgConfigManager: ThorgConfigManager,
      outFactory: OutFactory,
      processorCoroutineScope: CoroutineScope,
      internalObjects: InternalObjects,
    ): BackgroundFileChangeProcessorCoroutine {
      // Instance creation automatically starts a background co-routine.
      return BackgroundFileChangeProcessorCoroutine(
        stagingArea,
        internalObjects.fileChangeOutstandingEventsCounter,
        fileChangeEventProcessorL1,
        thorgConfigManager,
        outFactory,
        processorCoroutineScope,
        internalObjects.chaosSnail,
      )
    }
  }

  val out = outFactory.getOutForClass(BackgroundFileChangeProcessorCoroutine::class)

  init {
    // Launch the coroutine to listen to process events.
    processorCoroutineScope.launch {
      // Start the never ending loop (that will run until scope is cancelled) that catches
      // errors and logs.
      while (true) {
        try {
          singleRunWithDelay()
        } catch (e: CancellationException) {
          out.info("BackgroundProcessorCoroutine cancelled.")

          // Rethrow to propagate cancellation and allow the coroutine to end. o3-mini says
          // rethrowing is the most idiomatic way to handle cancellation.
          // (Example: Instead of having while loop with isActive check).
          throw e
        } catch (e: Exception) {
          out.log(e.toOutInput("unhandled_exception_during_file_change_processing"))
        }
      }
    }
  }

  private suspend fun singleRunWithDelay() {
    chaosSnail.touchSnail(BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun)

    if (stagingArea.isNotEmpty()) {
      var result: StagedResult? = null

      try {
        // We need the flush to be under the finally block otherwise we can end up being
        // stuck with file change counter, never reaching zero (if we throw after the flush).
        result = stagingArea.flush()

        fileChangeEventProcessorL1.process(result)
      } finally {
        if (result != null) {
          fileChangeOutstandingEventsCounter.eventsProcessed(result.size())
        }
      }
    }

    delayer.delayAsNeeded()
  }
}

private class Delayer(
  val thorgConfigManager: ThorgConfigManager,
) {
  private var stampAtLastDelay = currentMillis()

  /**
   * Delay's at least [[FileChangeProcessorConfig.minTimeToPassBetweenFlushes]] between flushes.
   *
   * This method is meant to be called serially after processing has been called
   * such that if the processing takes longer than our typical delay we will allow
   * the processing to finish prior to picking up the next batch.*/
  suspend fun delayAsNeeded() {
    val minMillisToPassBetweenFlushes =
      thorgConfigManager
        .fileChangeProcessorConfig()
        .minTimeToPassBetweenFlushes
        .inWholeMilliseconds

    // Compute the required delay to ensure that the total time spent in this loop
    // (processing time + delay) is at least MAX_MILLIS_TO_WAIT.
    //
    // Formula breakdown:
    // 1. `currentMillis() - stampStartMillis` -> Time taken by processing so far.
    // 2. `maxMillisToWait - (currentMillis() - stampStartMillis)` -> Remaining time to wait.
    // 3. `max(0L, X)` ensures we don't pass a negative value to `delay()`:
    //    - If processing took longer than MAX_MILLIS_TO_WAIT, delay is 0 (no extra waiting).
    //    - If processing took less time, we wait the remaining time to reach MAX_MILLIS_TO_WAIT.
    delay(
      max(0L, minMillisToPassBetweenFlushes - (currentMillis() - stampAtLastDelay)),
    )

    stampAtLastDelay = currentMillis()
  }
}
