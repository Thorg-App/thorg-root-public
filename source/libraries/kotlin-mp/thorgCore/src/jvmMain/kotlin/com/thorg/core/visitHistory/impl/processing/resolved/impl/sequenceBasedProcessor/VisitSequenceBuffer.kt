package com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.UnderMutex
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.out.OutFactory
import com.asgard.core.util.time.NowProvider
import com.asgard.core.util.time.currentMillis
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.FocusedNoteChangedEvent
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.data.ClosedFocusWindow
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.data.CurrentWindowState
import com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.data.OpenFocusWindow
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * This is in memory buffer that holds visit events prior
 * to them being processed into disk.
 *
 * This allows us to do processing the state related to the previous events for the note.
 * Such as figuring out whether we need to add auto-UNFOCUS event on note switch,
 * or discard FOCUS/UNFOCUS pair if it did not meet the
 * [Min Visitation Time Threshold](thorg://notes/uuopjd9qtf8raq8b6dreoll)
 *
 * [UnderMutex]: all operations on this class are expected to happen under external mutex. */
@UnderMutex
class VisitSequenceBuffer(
  outFactory: OutFactory,
  val visitationHistoryConfig: VisitationHistoryConfig,
  private val eventEmitter: EventEmitter?,
  val nowProvider: NowProvider = NowProvider.default(),
) : AsgardCloseable {
  val out = outFactory.getOutForClass(VisitSequenceBuffer::class)

  /**
   * Event in memory buffer single source of truth of what is staging
   * to be potentially persisted.
   *
   * Note we will enqueue focus events as they come into this buffer but when we
   * persist from the buffer we will only persist [ClosedFocusWindow] which
   * contains the start and end (focus + unfocus) events, any events in
   * between will be ignored for persistence, as we can derive that session
   * was active during that time.
   * */
  private val buffer: MutableList<ResolvedPendingVisitEvent> = ArrayList()

  // For rejecting out-of-order timestamps.
  private var lastEnqueuedToBufferTimestamp: Long = 0

  fun getLastEnqueuedToBufferTimestamp(): Long = lastEnqueuedToBufferTimestamp

  fun getCurrentWindowState(): CurrentWindowState = CurrentWindowState(this.getNoteInOpenFocusFromBufferOrNull())

  fun getNoteInOpenFocusFromBufferOrNull(): ResolvedPendingVisitEvent? {
    if (this.isEmpty()) {
      return null
    }

    val last = this.last()
    if (last.action != VisitAction.FOCUS) {
      return null
    }

    return last
  }

  /** @return true when enqueued, false otherwise.
   *
   * [UnderMutex] this entire class is expected to run under a mutex. We should consider adding its own
   * locking mechanism for robustness as of now it's a bit brittle. */
  @UnderMutex
  suspend fun conditionallyEnqueue(event: ResolvedPendingVisitEvent): Boolean {
    val currentWindowState: CurrentWindowState = this.getCurrentWindowState()

    // Should drop event will perform logging internally, if needed.
    if (shouldDropEvent(event, currentWindowState)) {
      return false
    }

    val hasNoteChangedHelperLogic = HasFocusNoteChangedHelperLogic()

    // Auto-UNFOCUS on note switch.
    if (event.action == VisitAction.FOCUS) {
      val openFocusWindow = currentWindowState.openFocusWindow

      if (openFocusWindow == null) {
        hasNoteChangedHelperLogic.openFocusWindowIsChangingFromNoNote(event)
      }

      if (openFocusWindow != null && openFocusWindow.noteId != event.noteId) {
        hasNoteChangedHelperLogic.openFocusWindowIsChangingToAnotherNote(openFocusWindow, event)

        injectUnfocusOnNoteSwitch(openFocusWindow, event)
      }
    }

    // Emit FocusedNoteChangedEvent if focus changed (createEventOrNull returns null if unchanged)
    hasNoteChangedHelperLogic.createEventOrNull()?.let { focusedNoteChangedEvent ->
      eventEmitter?.enqueueEventForEmission(focusedNoteChangedEvent)
    }

    logWarnIfBufferSizeExceeded()

    buffer.add(event) // Add at end
    lastEnqueuedToBufferTimestamp = event.timestampMillisSinceEpoch
    return true
  }

  @OptIn(ExperimentalTime::class)
  private var lastTimeWarnedAboutBufferSizeExceededMillis: Long =
    Instant.DISTANT_PAST.toEpochMilliseconds()

  @OptIn(ExperimentalTime::class)
  private suspend fun logWarnIfBufferSizeExceeded() {
    val threshold = this.visitationHistoryConfig.maxExpectedSizeOfVisitSequenceBuffer()

    if (
      buffer.size > threshold &&
      currentMillis() - lastTimeWarnedAboutBufferSizeExceededMillis > 120_000
    ) {
      out.warn(
        "buffer_size_exceeds_threshold",
        Val(buffer.size, ValType.COUNT, "buffer_size"),
        Val(threshold, ValType.COUNT, "threshold"),
      )

      lastTimeWarnedAboutBufferSizeExceededMillis = nowProvider.currentMillis()
    }
  }

  fun removeAll(predicate: (ResolvedPendingVisitEvent) -> Boolean) {
    buffer.removeAll(predicate)
  }

  fun remove(event: ResolvedPendingVisitEvent) {
    buffer.remove(event)
  }

  fun isNotEmpty(): Boolean = buffer.isNotEmpty()

  fun isEmpty(): Boolean = buffer.isEmpty()

  fun last(): ResolvedPendingVisitEvent = buffer.last()

  val size: Int get() = buffer.size

  fun filter(predicate: (ResolvedPendingVisitEvent) -> Boolean): List<ResolvedPendingVisitEvent> = buffer.filter(predicate)

  fun unfocusEvents(): List<ResolvedPendingVisitEvent> = buffer.filter { it.action == VisitAction.UNFOCUS }

  /**
   * Finds and removes all closed focus windows from the buffer.
   *
   * A closed focus window consists of:
   * - A FOCUS event
   * - A corresponding UNFOCUS event for the same note that comes after the FOCUS
   * - All events in between (inclusive)
   *
   * Algorithm (single pass):
   * 1. Iterate through buffer once
   * 2. Track open windows per note (earliest FOCUS and its index)
   * 3. When UNFOCUS is encountered, match with open FOCUS for that note
   * 4. Mark all events for that note in the time window for removal
   * 5. Remove all marked events at the end
   *
   * @return List of ClosedFocusWindow instances, already ordered by focus timestamp
   */
  fun getAndRemoveClosedFocusWindows(): List<ClosedFocusWindow> {
    val closedWindows = mutableListOf<ClosedFocusWindow>()

    var windowStartIndex: Int = 0
    var lastClosedWindowEndIndex: Int = -1
    buffer.forEachIndexed { index, event ->
      if (event.action == VisitAction.UNFOCUS) {
        closedWindows.add(
          ClosedFocusWindow(
            firstFocusEvent = buffer[windowStartIndex],
            closingUnfocusEvent = event,
          ),
        )

        lastClosedWindowEndIndex = index
        // Close the window
        windowStartIndex = index + 1
      }
    }

    if (lastClosedWindowEndIndex >= 0) {
      // Remove closed window events from buffer
      buffer.subList(0, lastClosedWindowEndIndex + 1).clear()
    }

    return closedWindows
  }

  /** [AutoUnfocus: On Selection of New Note](thorg://notes/q1du9hbvayilqgbn9eu9qij) */
  @AnchorPoint("anchor_point.gChTnlDil64gM8SMeARYPsYN.E")
  private suspend fun injectUnfocusOnNoteSwitch(
    openFocusWindow: OpenFocusWindow,
    receivedEvent: ResolvedPendingVisitEvent,
  ) {
    require(openFocusWindow.noteId != receivedEvent.noteId) {
      "injectUnfocusOnNoteSwitch should only be called when note IDs differ."
    }

    // Inject auto-UNFOCUS for previous note at switch timestamp
    val autoUnfocus =
      ResolvedPendingVisitEvent(
        noteId = openFocusWindow.noteId,
        action = VisitAction.UNFOCUS,
        timestampMillisSinceEpoch = receivedEvent.timestampMillisSinceEpoch,
      )

    this.conditionallyEnqueue(autoUnfocus)

    out.info(
      "injected_auto_unfocus_on_switch",
      Val(openFocusWindow.noteId, ValType.NOTE_ID, "previous_note"),
      Val(receivedEvent.noteId, ValType.NOTE_ID, "new_note"),
      Val(receivedEvent.timestampMillisSinceEpoch, ValType.MILLIS_STAMP, "switch_timestamp"),
    )
  }

  private suspend fun shouldDropEvent(
    event: ResolvedPendingVisitEvent,
    currentWindowState: CurrentWindowState,
  ): Boolean {
    // Reject out-of-order events (but allow equal timestamps for FOCUS+UNFOCUS at same time)
    if (event.timestampMillisSinceEpoch < this.getLastEnqueuedToBufferTimestamp()) {
      out.warn(
        "rejecting_out_of_order_event",
        Val(event.timestampMillisSinceEpoch, ValType.MILLIS_STAMP, "event_timestamp"),
        Val(this.getLastEnqueuedToBufferTimestamp(), ValType.MILLIS_STAMP, "last_processed_timestamp"),
      )

      return true // Drop the event after we logged it.
    }

    if (event.action == VisitAction.UNFOCUS &&
      !currentWindowState.hasOpenFocusWindowReadyForUnfocus(event)
    ) {
      out.info(
        "drop_unfocus_without_matching_open_focus_window",
        event.toVal("rejected_unfocus"),
      )

      return true // Drop the event after we logged it.
    }

    // FALSE: should NOT drop.
    return false
  }

  @UnderMutex
  override suspend fun close() {
    // 2. Get currently focused note from buffer
    // (reasonably safe - cadence should be stopped by now)
    val focusedNote = getNoteInOpenFocusFromBufferOrNull()

    // 3. If focused, inject UNFOCUS event
    if (focusedNote != null) {
      val unfocusEvent =
        ResolvedPendingVisitEvent(
          noteId = focusedNote.noteId,
          action = VisitAction.UNFOCUS,
          timestampMillisSinceEpoch = nowProvider.currentMillis(),
        )

      val wasEnqueued = conditionallyEnqueue(unfocusEvent)

      if (!wasEnqueued) {
        out.warn(
          "final_unfocus_injection_failed",
          unfocusEvent.toVal("unfocus_event"),
        )
      } else {
        out.debug("final_unfocus_injected") {
          listOf(focusedNote.toVal("unfocus_injected_on_close"))
        }
      }
    }
  }

  /** Method exposed for writing unit tests. */
  fun getSnapshotBufferToTests(): List<ResolvedPendingVisitEvent> = buffer.toList()
}

/**
 * Tracks whether the focused note has changed and captures the relevant note IDs.
 *
 * There are two possibilities for note in focus to change:
 *  1) there was no note in focus (previousNoteId will be null)
 *  2) note in focus has changed (previousNoteId will be the old note's ID)
 */
private class HasFocusNoteChangedHelperLogic {

  private var previousNoteId: String? = null
  private var newNoteId: String? = null

  fun openFocusWindowIsChangingToAnotherNote(
    previousWindow: OpenFocusWindow,
    newEvent: ResolvedPendingVisitEvent,
  ) {
    require(newEvent.action == VisitAction.FOCUS)

    previousNoteId = previousWindow.noteId
    newNoteId = newEvent.noteId
  }

  fun openFocusWindowIsChangingFromNoNote(newEvent: ResolvedPendingVisitEvent) {
    require(newEvent.action == VisitAction.FOCUS)

    previousNoteId = null
    newNoteId = newEvent.noteId
  }

  fun hasFocusNoteChanged(): Boolean = newNoteId != null

  /**
   * Returns the FocusedNoteChangedEvent if the focus changed, null otherwise.
   */
  fun createEventOrNull(): FocusedNoteChangedEvent? {
    val newId = newNoteId ?: return null
    return FocusedNoteChangedEvent(
      previousNoteId = previousNoteId,
      newNoteId = newId,
    )
  }
}