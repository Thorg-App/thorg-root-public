package com.thorg.core.visitHistory.data

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValConvertible
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.NoteId
import com.thorg.core.serialization.JsonUtil
import kotlinx.serialization.Serializable

/**
 *  Prequel to [ResolvedPendingVisitEvent] it does not yet have a [NoteId],
 *  and could be NOT even a note in which case we would NOT record
 *  the visit event.*/
@Serializable
data class UnresolvedPendingVisitEvent(
  val path: FilePath,
  val action: VisitAction,
  val timestampMillisSinceEpoch: Long,
) : ValConvertible {
  override fun toVal(): Val = Val(this, ValType.UNRESOLVED_VISIT_EVENT)
}

/**
 * Pending visit event that has been deemed to be a note.
 *
 * Pending means, we don't know yet whether it will be written to a
 * [Visit history File](thorg://notes/uxidmwluyccup7we4z4aip2).
 * */
@Serializable
data class ResolvedPendingVisitEvent(
  val noteId: NoteId,
  val action: VisitAction,
  val timestampMillisSinceEpoch: Long,
  /**
   * This exists primarily to power the
   * [Override of Minimum visitation threshold on note creation](thorg://notes/2gw4dznqxnq0e48r230topw)
   * functionality. Which we will be setting to 0 millis when it's a brand-new
   * note, which means that the FOCUS event should be recorded immediately.
   *  */
  @AnchorPoint("anchor_point.ixxnv8PCE5PxJ6q52yKfA0y2.E")
  val minThresholdDurationOverrideMillis: Long? = null,
) : AsgardSerializable {
  val isNewlyCreatedOverride: Boolean =
    minThresholdDurationOverrideMillis != null &&
      minThresholdDurationOverrideMillis == 0L

  fun toVisitHistoryEvent(): VisitHistoryEvent =
    VisitHistoryEvent(
      action = action,
      timestampMillis = timestampMillisSinceEpoch,
    )

  fun toUnfocus(timestampMillis: Long) =
    ResolvedPendingVisitEvent(
      noteId = noteId,
      action = VisitAction.UNFOCUS,
      timestampMillisSinceEpoch = timestampMillis,
      minThresholdDurationOverrideMillis = minThresholdDurationOverrideMillis,
    )

  fun isNewerTimestampThan(other: ResolvedPendingVisitEvent): Boolean = this.timestampMillisSinceEpoch > other.timestampMillisSinceEpoch

  fun isSameTimestampAs(other: ResolvedPendingVisitEvent): Boolean = this.timestampMillisSinceEpoch == other.timestampMillisSinceEpoch

  fun toVal(description: String? = null): Val = Val(this, ValType.PENDING_VISIT_EVENT, description = description)

  override fun toJson(): String = JsonUtil.Companion.toJson(serializer(), this)
}
