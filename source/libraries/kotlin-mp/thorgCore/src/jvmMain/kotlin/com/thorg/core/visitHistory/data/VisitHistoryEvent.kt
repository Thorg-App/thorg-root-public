package com.thorg.core.visitHistory.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.DeserializationException
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.serialization.kotlinxJsonSerializer
import kotlinx.serialization.Serializable

/**
 * [Visit history file Content Format](thorg://notes/gos36f970ejrun6glze9asj)
 * */
@Serializable
data class VisitHistoryEvent(
  val action: VisitAction,
  /** Timestamp millis since epoch */
  val timestampMillis: Long,
) : AsgardSerializable {
  companion object {
    fun uncompactDeserialize(compactedString: String): VisitHistoryEvent {
      if (compactedString.isBlank()) {
        throw DeserializationException(
          "Cannot deserialize empty or blank string",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
        )
      }

      val parts = compactedString.split(":")
      if (parts.size != 2) {
        throw DeserializationException(
          "Invalid format: expected exactly one colon separator",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
          Val(parts.size, ValType.COUNT),
        )
      }

      val actionString = parts[0]
      val timestampString = parts[1]

      if (actionString.isEmpty()) {
        throw DeserializationException(
          "Action type cannot be empty",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
        )
      }

      if (timestampString.isEmpty()) {
        throw DeserializationException(
          "Timestamp cannot be empty",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
        )
      }

      val action =
        try {
          VisitAction.fromShortName(actionString)
        } catch (e: IllegalArgumentException) {
          throw DeserializationException(
            "Invalid action type",
            e,
            Val(actionString, ValType.VISIT_ACTION),
            Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
          )
        }

      val timestampMillis =
        try {
          val parsedStamp = timestampString.toLong()
          if (parsedStamp < 0) {
            throw DeserializationException(
              "Timestamp cannot be negative",
              IllegalArgumentException(),
              Val(parsedStamp, ValType.MILLIS_STAMP),
              Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
            )
          }
          parsedStamp
        } catch (e: NumberFormatException) {
          throw DeserializationException(
            "Invalid timestamp format: must be a valid long integer",
            e,
            Val(timestampString, ValType.STRING_USER_AGNOSTIC),
            Val(compactedString, ValType.VISIT_EVENT_COMPACTED),
          )
        }

      return VisitHistoryEvent(action, timestampMillis)
    }
  }

  fun compactSerialized(): String = "${action.shortName}:$timestampMillis"

  fun toVal(): Val = Val(this, ValType.VISIT_HISTORY_EVENT)

  override fun toJson(): String = kotlinxJsonSerializer.encodeToString(serializer(), this)
}
