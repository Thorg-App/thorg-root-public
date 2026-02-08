@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.out.impl

import com.asgard.core.context.getCurrentRequestId
import com.asgard.core.out.OutInput
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.threadInfoProvider
import com.asgard.core.platform.pidGetter
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.getAndUpdate
import kotlin.reflect.KClass
import kotlin.time.Clock

private val threadInfoProvider = threadInfoProvider()
private val pidGetter = pidGetter()
private val sequenceNumBackendCounter = atomic(0L)

interface OutDataLineBuilder {
  /**
   * Builds an OutDataLine from the given input.
   *
   * Suspend function to allow reading request ID from coroutine context.
   *
   * @param outInput Input data for the log line
   * @return Complete log line with metadata, including request ID if available
   */
  suspend fun buildOutDataLine(outInput: OutInput): OutDataLine
}

class OutDataLineBuilderImpl(
  private val clock: Clock,
  private val classHoldingOut: KClass<*>,
) : OutDataLineBuilder {
  override suspend fun buildOutDataLine(outInput: OutInput): OutDataLine {
    // Get the log sequence number & timestamp as early as possible in the function.
    //
    // While we know we will re-assign this, when I benchmarked clock.now()
    // it showed to be about 100nanoseconds, so deeming worth it to avoid !! operator.
    var logTimestamp = clock.now()
    val sequenceNumBackend =
      sequenceNumBackendCounter.getAndUpdate { prev: Long ->
        // We re-assign timestamp here so that the timestamps order always aligns
        // with the log sequence number order, even when logging is under heavy load
        // from multiple threads. Without this, there are rare cases where the
        // timestamps and sequence numbers appear out of sync under heavy load.
        // And when inspecting such logs, (example induced by race condition testing)
        // it takes on additional cognitive load to process out of sync sequence
        // numbers and timestamps.
        logTimestamp = clock.now()

        prev + 1
      }
    val sequenceMetadata =
      OutDataLine.SequenceMetadata(
        logTimestamp,
        sequenceNumBackend,
      )

    // Read request ID from coroutine context (null if not set)
    val requestId = getCurrentRequestId()

    val outDataLine =
      OutDataLine(
        sequenceMetadata,
        outInput.clazz ?: classHoldingOut.simpleName ?: "",
        outInput.logLevel,
        outInput.message,
        outInput.values,
        outInput.threadInfo ?: threadInfoProvider.getThreadInfo(),
        requestId, // Auto-populated from coroutine context
        pidGetter.getPID(),
      )
    return outDataLine
  }
}
