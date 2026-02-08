package com.thorg.core.visitHistory.data

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.DeserializationException

/**
 * Represents a completed visit to a note (FOCUS followed by UNFOCUS).
 *
 * Persisted in compact format: `<focusTimestampMillis>:<durationOfVisitMillis>`
 *
 * Example: `1704067200000:60000` represents a visit that started at timestamp 1704067200000
 * and lasted 60000 milliseconds (1 minute).
 */
data class VisitPair(
  /** Timestamp millis since epoch when FOCUS started */
  val focusTimestampMillis: Long,
  /** Duration of visit in millis (UNFOCUS timestamp - FOCUS timestamp) */
  val durationOfVisitMillis: Long,
) {
  /** Timestamp millis since epoch when UNFOCUS occurred */
  val unfocusTimestampMillis: Long
    get() = focusTimestampMillis + durationOfVisitMillis

  /** Serializes to compact format: `<focusTimestampMillis>:<durationOfVisitMillis>` */
  fun compactSerialized(): String = "$focusTimestampMillis:$durationOfVisitMillis"

  companion object {
    /**
     * Deserializes from compact format: `<focusTimestampMillis>:<durationOfVisitMillis>`
     *
     * @throws DeserializationException if the format is invalid
     */
    fun uncompactDeserialize(compactedString: String): VisitPair {
      if (compactedString.isBlank()) {
        throw DeserializationException(
          "Cannot deserialize empty or blank string",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
        )
      }

      val parts = compactedString.split(":")
      if (parts.size != 2) {
        throw DeserializationException(
          "Invalid format: expected exactly one colon separator",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
          Val(parts.size, ValType.COUNT),
        )
      }

      val focusTimestampString = parts[0]
      val durationString = parts[1]

      if (focusTimestampString.isEmpty()) {
        throw DeserializationException(
          "Focus timestamp cannot be empty",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
        )
      }

      if (durationString.isEmpty()) {
        throw DeserializationException(
          "Duration cannot be empty",
          IllegalArgumentException(),
          Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
        )
      }

      val focusTimestampMillis =
        try {
          val parsedStamp = focusTimestampString.toLong()
          if (parsedStamp < 0) {
            throw DeserializationException(
              "Focus timestamp cannot be negative",
              IllegalArgumentException(),
              Val(parsedStamp, ValType.MILLIS_STAMP),
              Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
            )
          }
          parsedStamp
        } catch (e: NumberFormatException) {
          throw DeserializationException(
            "Invalid focus timestamp format: must be a valid long integer",
            e,
            Val(focusTimestampString, ValType.STRING_USER_AGNOSTIC),
            Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
          )
        }

      val durationOfVisitMillis =
        try {
          val parsedDuration = durationString.toLong()
          if (parsedDuration < 0) {
            throw DeserializationException(
              "Duration cannot be negative",
              IllegalArgumentException(),
              Val(parsedDuration, ValType.MILLIS_DELAY),
              Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
            )
          }
          parsedDuration
        } catch (e: NumberFormatException) {
          throw DeserializationException(
            "Invalid duration format: must be a valid long integer",
            e,
            Val(durationString, ValType.STRING_USER_AGNOSTIC),
            Val(compactedString, ValType.VISIT_PAIR_COMPACTED),
          )
        }

      return VisitPair(focusTimestampMillis, durationOfVisitMillis)
    }
  }
}
