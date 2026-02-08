package com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.UnderMutex
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.NowProvider
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.data.core.NoteId
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitPairWriteRequest
import com.thorg.core.visitHistory.impl.persistence.EnqueuerToVisitWriteChannel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Pure processing logic for visit events using simplified two-pass algorithm.
 *
 * **KISS Principle**: Wait to write FOCUS until UNFOCUS arrives
 *
 * Pass 1: TTL-based auto-unfocus detection (idle timeout)
 * Pass 2: Write FOCUS+UNFOCUS pairs (when UNFOCUS is present)
 *
 * Key simplifications:
 * - Buffer is single source of truth (no tracking fields)
 * - FOCUS written only when UNFOCUS arrives (atomic pairs)
 * - No duplicate writes (FOCUS written exactly once)
 * - No deduplication needed in Visit History File
 * - Session duration known precisely (FOCUS → UNFOCUS)
 */
class SingleIterationProcessor(
  private val nowProvider: NowProvider,
  val visitationHistoryConfig: VisitationHistoryConfig, // Made public for test access
  private val writeEventsChannel: EnqueuerToVisitWriteChannel,
  private val eventEmitter: EventEmitter?,
  outFactory: OutFactory,
) : AsgardCloseable {
  private val out = outFactory.getOutForClass(SingleIterationProcessor::class)

  // Mutex protects ALL buffer operations
  private val mutex: Mutex = Mutex()

  private val visitSequenceBuffer: VisitSequenceBuffer =
    VisitSequenceBuffer(
      outFactory,
      visitationHistoryConfig,
      eventEmitter,
    )

  /**
   * Add event to buffer. Validates timestamp ordering.
   * Injects auto-UNFOCUS on note switch to maintain buffer consistency.
   */
  suspend fun enqueueEvent(event: ResolvedPendingVisitEvent) {
    mutex.withLock {
      visitSequenceBuffer.conditionallyEnqueue(event)

      out.debug("event_enqueued") {
        listOf(
          event.toVal(),
          Val(visitSequenceBuffer.size, ValType.COUNT, "buffer_size"),
        )
      }
    }
  }

  /**
   * Check if buffer is empty (all events processed).
   * Used by awaitUnfocusWriteCompletion().
   */
  suspend fun isBufferEmpty(): Boolean =
    mutex.withLock {
      visitSequenceBuffer.isEmpty()
    }

  /**
   * Removes all pending events from buffer for the given note ID.
   * Used when deregistering a vault to clear stale focus.
   */
  suspend fun dropEventsForNoteId(noteId: String) {
    mutex.withLock {
      visitSequenceBuffer.removeAll { event -> event.noteId == noteId }
    }
  }

  /**
   * Get the currently focused note according to buffer events.
   * Returns noteId of last FOCUS event in buffer, or null if no focused note.
   * Used by close() to inject final UNFOCUS.
   */
  suspend fun getCurrentOpenFocusWindowNoteId(): NoteId? =
    mutex.withLock {
      visitSequenceBuffer.getNoteInOpenFocusFromBufferOrNull()?.noteId
    }

  /**
   * Execute one processing iteration (Pass 1 + Pass 2).
   * Called periodically by cadence timer.
   */
  suspend fun processOnce() {
    mutex.withLock {
      processOnceWithoutMutex()
    }
  }

  private suspend fun processOnceWithoutMutex() {
    val now = nowProvider.currentMillis()

    // Pass 1: TTL auto-unfocus detection
    performPass1AutoUnfocusDetection(now)

    // Pass 2: Write FOCUS+UNFOCUS pairs
    performPass2WritePairs()
  }

  /**
   * Pass 1: TTL-based auto-unfocus detection only.
   *
   * Injects synthetic UNFOCUS event if focused note has been idle beyond TTL.
   * Uses buffer as single source of truth (no tracking fields).
   */
  @UnderMutex
  private suspend fun performPass1AutoUnfocusDetection(now: Long) {
    val openFocusWindow = visitSequenceBuffer.getCurrentWindowState().openFocusWindow

    if (openFocusWindow != null) {
      val idleTime = now - openFocusWindow.latestFocusTimestampMillisSinceEpoch
      val autoUnfocusTtl = visitationHistoryConfig.autoUnfocusTtlMillis()

      if (idleTime > autoUnfocusTtl) {
        // @AnchorPoint("anchor_point.kZEqgOpxYrKcwNw6VeqdwbE1.E")
        // TTL expired - inject auto-UNFOCUS
        val autoUnfocusTime = openFocusWindow.latestFocusTimestampMillisSinceEpoch + autoUnfocusTtl

        val autoUnfocusEvent =
          ResolvedPendingVisitEvent(
            noteId = openFocusWindow.noteId,
            action = VisitAction.UNFOCUS,
            timestampMillisSinceEpoch = autoUnfocusTime,
          )

        val wasEnqueued = visitSequenceBuffer.conditionallyEnqueue(autoUnfocusEvent)

        if (wasEnqueued) {
          out.debug("injected_auto_unfocus_due_to_ttl") {
            listOf(
              autoUnfocusEvent.toVal("enqueued_event"),
              Val(idleTime, ValType.MILLIS_DELAY, "idle_time_ms"),
              Val(autoUnfocusTtl, ValType.MILLIS_DELAY, "ttl_ms"),
              Val(autoUnfocusTime, ValType.MILLIS_STAMP, "unfocus_timestamp"),
            )
          }
        } else {
          // We always expect auto unfocus event to be enqueued successfully.
          out.error(
            "auto_unfocus_injection_failed_event_dropped",
            autoUnfocusEvent.toVal("rejected_event"),
            Val(idleTime, ValType.MILLIS_DELAY, "idle_time_ms"),
            Val(autoUnfocusTtl, ValType.MILLIS_DELAY, "ttl_ms"),
            Val(autoUnfocusTime, ValType.MILLIS_STAMP, "unfocus_timestamp"),
          )
        }
      }
    }
  }

  /**
   * Pass 2: Write completed visit pairs.
   *
   * KISS: Wait to write FOCUS until UNFOCUS arrives (simplifies the approach).
   * Now writes atomic VisitPair instead of separate FOCUS/UNFOCUS events.
   */
  @UnderMutex
  private suspend fun performPass2WritePairs() {
    // If there were any closed windows they were already removed from the buffer by
    // means of calling this method, so we don't need to do any buffer clean
    // up at this level, we only need to figure out whether to write the events or not.
    val closedWindows = visitSequenceBuffer.getAndRemoveClosedFocusWindows()

    closedWindows.forEach { closedWindow ->
      if (closedWindow.doesMeetMinThreshold(visitationHistoryConfig)) {
        this.writeEventsChannel.enqueueForWrite(
          VisitPairWriteRequest(
            visitPair = closedWindow.toVisitPair(),
            noteId = closedWindow.noteId,
          ),
        )
      }
    }
  }

  /**
   * [AutoUnfocus: On Shutdown](thorg://notes/x4sjrp81wmrjg6hedofha9e)
   *  */
  @AnchorPoint("anchor_point.uQencsm16d8jgNOaOtkGJwtO")
  override suspend fun close() {
    mutex.withLock {
      // Close the buffer so that any open windows are closed.
      this.visitSequenceBuffer.close()

      // 4. Do final processing pass (process injected UNFOCUS)
      this.processOnceWithoutMutex()
    }
  }

  /**
   * NOTE: this will get the [FocusedNoteId] that has reached [SingleIterationProcessor]
   * to get the actual focused note id we need to wait for events to reach the
   * [SingleIterationProcessor]. Hence, do not use this method directly from outside.
   * */
  @Suppress("FoldInitializerAndIfToElvis")
  fun getFocusedNoteId(): FocusedNoteId? {
    val noteId = this.visitSequenceBuffer.getNoteInOpenFocusFromBufferOrNull()?.noteId

    if (noteId == null) {
      return null
    }

    return FocusedNoteId(noteId)
  }
}
