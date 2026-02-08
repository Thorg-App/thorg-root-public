package com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.toVal
import com.asgard.core.out.OutFactory
import com.thorg.core.Constants.VisitHistory.RESOLVED_SEQUENCE_PROCESSOR_CADENCE
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import com.thorg.core.visitHistory.impl.persistence.VisitWriteChannel
import com.thorg.core.visitHistory.impl.processing.resolved.ResolvedPendingVisitEventProcessor
import kotlinx.coroutines.*
import kotlin.time.Duration
import kotlin.time.measureTime

/**
 * Buffering-based visit event processor with fixed cadence.
 *
 * Responsibilities:
 * - Implements ResolvedPendingVisitEventProcessor interface
 * - Schedules periodic processing (50ms cadence)
 * - Manages Awaitable completion for enqueuePending()
 * - Handles close() lifecycle
 *
 * See: [Architecture Doc](.ai_out/sequenced-visit-event-processor/ARCHITECT__PUBLIC.md)
 */
@AnchorPoint("anchor_point.5MQSpZL3TyEhEr1wYNKI4L19.E")
class SequencedResolvedPendingVisitEventProcessor(
  val singleIterationProcessor: SingleIterationProcessor, // Made public for test access
  private val writeEventsChannel: VisitWriteChannel,
  outFactory: OutFactory,
  private val coroutineScope: CoroutineScope, // Injected scope for proper lifecycle
  private val cadenceDelay: Duration = RESOLVED_SEQUENCE_PROCESSOR_CADENCE,
) : ResolvedPendingVisitEventProcessor {
  private val out = outFactory.getOutForClass(SequencedResolvedPendingVisitEventProcessor::class)

  // Start cadence coroutine
  private val cadenceJob: Job =
    coroutineScope.launch {
      // Log cadence start (within coroutine context to allow suspend)
      out.debug("cadence_started") {
        listOf(cadenceDelay.toVal("cadence"))
      }

      while (isActive) {
        delay(cadenceDelay)

        try {
          singleIterationProcessor.processOnce()
        } catch (e: CancellationException) {
          throw e // Propagate cancellation
        } catch (e: Exception) {
          out.error("cadence_processing_failed", Val(e))
        }
      }
    }

  override suspend fun enqueuePending(resolvedPendingVisitEvent: ResolvedPendingVisitEvent) {
    singleIterationProcessor.enqueueEvent(resolvedPendingVisitEvent)
  }

  override suspend fun awaitUnfocusWriteCompletion(timeout: Duration) {
    // Strategy: Wait for buffer to empty.
    //
    // Note: Uses delay() for polling per architecture decision (PARETO trade-off).
    // This method is only called by tests and close() - not performance-critical.
    // Alternative (event-driven notification) would add complexity without meaningful benefit.

    val elapsed =
      measureTime {
        withTimeout(timeout) {
          while (!singleIterationProcessor.isBufferEmpty()) {
            // Wait one cadence period between checks. Delay is also a suspension
            // point that allows withTimeout to work. Our infinite loop is avoided
            // due to timeout.
            delay(cadenceDelay)
          }
        }
      }

    out.debug("buffer_drained_unfocus") {
      listOf(Val(elapsed.inWholeMilliseconds, ValType.MILLIS_STAMP, "elapsed_millis"))
    }

    // Then await write channel (ensure writes completed)
    writeEventsChannel.await(timeout - elapsed)

    out.debug("unfocus_write_completion_awaited") {
      listOf(Val(timeout.inWholeMilliseconds, ValType.MILLIS_STAMP, "timeout_millis"))
    }
  }

  override fun getFocusedNoteId(): FocusedNoteId? = this.singleIterationProcessor.getFocusedNoteId()

  override suspend fun dropEventsForNoteId(noteId: String) {
    singleIterationProcessor.dropEventsForNoteId(noteId)
  }

  override suspend fun close() {
    out.debug("closing_processor") { emptyList() }

    // 1. Cancel cadence coroutine (stop periodic processing)
    cadenceJob.cancel()
    cadenceJob.join() // Wait for current processOnce() to complete

    singleIterationProcessor.close()
  }
}
