package com.asgardjvm.core

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class DateFormatUtil {
  companion object {
    fun formatDateForTextOut(epochMillis: Long) = "${formatDateStampInLocalZone(epochMillis)} (${formatMillisToRelativeTime(epochMillis)})"

    fun formatDateStampInLocalZone(epochMillis: Long) = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toString()

    fun formatMillisToRelativeTime(epochMillis: Long): String {
      val now = Instant.now().toEpochMilli()

      val duration = Duration.ofMillis(now - epochMillis)

      return when {
        duration.toDays() > 0 -> "${duration.toDays()} days ago"
        duration.toHours() > 0 -> "${duration.toHours()} hours ago"
        duration.toMinutes() > 0 -> "${duration.toMinutes()} minutes ago"
        else -> "Just now"
      }
    }
  }
}
