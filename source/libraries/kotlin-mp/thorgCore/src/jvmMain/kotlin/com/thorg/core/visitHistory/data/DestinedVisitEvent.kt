package com.thorg.core.visitHistory.data

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.util.verify
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryFile

/**
 * [VisitHistoryEvent] that has destination of [VisitHistoryFile] */
data class DestinedVisitEvent(
  val visitHistoryEvent: VisitHistoryEvent,
  val visitFile: VisitHistoryFile,
) {
  fun toUnfocusEvent(newTimestampMillisSinceEpoch: Long): DestinedVisitEvent {
    verify(this.visitHistoryEvent.action == VisitAction.FOCUS) {
      MessageWithValues(
        "Cannot convert to UNFOCUS event, current action is not FOCUS.",
        Val(this, ValType.OBJ_USER_SPECIFIC),
      )
    }

    return DestinedVisitEvent(
      visitHistoryEvent =
        visitHistoryEvent.copy(
          action = VisitAction.UNFOCUS,
          timestampMillis = newTimestampMillisSinceEpoch,
        ),
      visitFile = visitFile,
    )
  }
}
