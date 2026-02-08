package com.thorg.core.visitHistory.impl.processing.resolved.impl.sequenceBasedProcessor.data

import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitPair

/** The state of the buffer, primarily used to check whether we have focused window open. */
data class CurrentWindowState(
  /**
   * If there is no last focused event then there is no OPEN focus window at the moment. */
  private val lastFocusEvent: ResolvedPendingVisitEvent?,
) {
  init {
    if (lastFocusEvent != null) {
      require(lastFocusEvent.action == VisitAction.FOCUS) {
        "lastFocusEvent must be of action FOCUS when it is not null."
      }
    }
  }

  fun hasOpenFocusWindowReadyForUnfocus(event: ResolvedPendingVisitEvent): Boolean {
    require(event.action == VisitAction.UNFOCUS) {
      "Only UNFOCUS events can be checked for matching open focus window."
    }

    return lastFocusEvent != null && lastFocusEvent.noteId == event.noteId
  }

  val openFocusWindow: OpenFocusWindow? =
    if (lastFocusEvent != null) {
      OpenFocusWindow(lastFocusEvent)
    } else {
      null
    }

  val openWindowNotId: NoteId? get() = lastFocusEvent?.noteId
}

/**
 * Open focus window is when we have a FOCUS that does not YET have
 * an UNFOCUS closing the focus window. */
data class OpenFocusWindow(
  private val lastFocusEvent: ResolvedPendingVisitEvent,
) {
  val latestFocusTimestampMillisSinceEpoch: Long get() = lastFocusEvent.timestampMillisSinceEpoch

  val noteId: NoteId get() = lastFocusEvent.noteId
}

/**
 * Closed focus window represents a complete FOCUS+UNFOCUS pair.
 */
data class ClosedFocusWindow(
  private val firstFocusEvent: ResolvedPendingVisitEvent,
  private val closingUnfocusEvent: ResolvedPendingVisitEvent,
) {
  fun doesMeetMinThreshold(visitHistoryConfig: VisitationHistoryConfig): Boolean {
    val threshold =
      firstFocusEvent.minThresholdDurationOverrideMillis
        ?: visitHistoryConfig.minVisitationMillis()

    return sessionDurationMillis >= threshold
  }

  init {
    require(firstFocusEvent.action == VisitAction.FOCUS) {
      "firstFocusEvent must be of action FOCUS."
    }
    require(closingUnfocusEvent.action == VisitAction.UNFOCUS) {
      "closingUnfocusEvent must be of action UNFOCUS."
    }
    require(firstFocusEvent.noteId == closingUnfocusEvent.noteId) {
      "FOCUS and UNFOCUS events must be for the same note."
    }
    require(firstFocusEvent.timestampMillisSinceEpoch <= closingUnfocusEvent.timestampMillisSinceEpoch) {
      "FOCUS timestamp must be before or equal to UNFOCUS timestamp."
    }
  }

  val noteId: NoteId get() = firstFocusEvent.noteId
  val focusTimestamp: Long get() = firstFocusEvent.timestampMillisSinceEpoch
  val unfocusTimestamp: Long get() = closingUnfocusEvent.timestampMillisSinceEpoch
  val sessionDurationMillis: Long get() = unfocusTimestamp - focusTimestamp
  val focusEvent: ResolvedPendingVisitEvent get() = firstFocusEvent
  val unfocusEvent: ResolvedPendingVisitEvent get() = closingUnfocusEvent

  /** Converts to [VisitPair] for persistence. */
  fun toVisitPair(): VisitPair =
    VisitPair(
      focusTimestampMillis = focusTimestamp,
      durationOfVisitMillis = sessionDurationMillis,
    )
}
