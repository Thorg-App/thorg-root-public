@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.util.time

import com.asgard.core.data.DateFilterRange
import kotlinx.datetime.*
import kotlin.time.Clock

/**
 * Represents a specification for calculating a time range relative to the current time.
 * This sealed interface allows declarative time definitions that can be converted to date ranges.
 */
sealed interface RelativePastTime {
  /**
   * Converts this TimeSpec to a time range using the system's current time and timezone.
   * @return A DateFilterRange representing the time range
   */
  fun toTimeRange(): DateFilterRange

  companion object {
    internal fun createTimeRangeFromInstant(fromTime: kotlinx.datetime.Instant): DateFilterRange {
      // Convert kotlinx.datetime.Instant to kotlin.time.Instant
      val kotlinTimeInstant = kotlin.time.Instant.fromEpochMilliseconds(fromTime.toEpochMilliseconds())
      return DateFilterRange(kotlinTimeInstant, null)
    }

    internal fun getCurrentSystemTime(): kotlinx.datetime.Instant = Clock.System.now()

    internal fun getCurrentSystemTimeZone(): TimeZone = TimeZone.currentSystemDefault()

    internal fun getCurrentLocalDate(): LocalDate {
      val timezone = getCurrentSystemTimeZone()
      val now = getCurrentSystemTime()
      return now.toLocalDateTime(timezone).date
    }

    internal fun calculateStartOfDay(date: LocalDate): kotlinx.datetime.Instant {
      val timezone = getCurrentSystemTimeZone()
      return date.atStartOfDayIn(timezone)
    }

    // Factory methods for creating TimeSpec instances
    fun hours(hours: Int): RelativePastTime = HoursAgo(hours)

    fun days(days: Int): RelativePastTime = DaysAgo(days)

    fun weeks(weeks: Int): RelativePastTime = WeeksAgo(weeks)

    fun months(months: Int): RelativePastTime = MonthsAgo(months)

    fun years(years: Int): RelativePastTime = YearsAgo(years)

    fun startOfDay(): RelativePastTime = StartOfToday

    fun startOfYesterday(): RelativePastTime = StartOfYesterday
  }

  /**
   * Time specification for X hours ago from now
   */
  data class HoursAgo(
    val hours: Int,
  ) : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val now = getCurrentSystemTime()
      val fromTime = now.minus(hours, DateTimeUnit.HOUR)
      return createTimeRangeFromInstant(fromTime)
    }
  }

  /**
   * Time specification for X days ago from now, starting at the beginning of that day
   */
  data class DaysAgo(
    val days: Int,
  ) : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val currentDate = getCurrentLocalDate()
      val fromDate = currentDate.minus(days, DateTimeUnit.DAY)
      val fromTime = calculateStartOfDay(fromDate)
      return createTimeRangeFromInstant(fromTime)
    }
  }

  /**
   * Time specification for X weeks ago from now, starting at the beginning of that day
   */
  data class WeeksAgo(
    val weeks: Int,
  ) : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val currentDate = getCurrentLocalDate()
      val fromDate = currentDate.minus(weeks * 7, DateTimeUnit.DAY)
      val fromTime = calculateStartOfDay(fromDate)
      return createTimeRangeFromInstant(fromTime)
    }
  }

  /**
   * Time specification for X months ago from now, starting at the beginning of that day
   */
  data class MonthsAgo(
    val months: Int,
  ) : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val currentDate = getCurrentLocalDate()
      val fromDate = currentDate.minus(months, DateTimeUnit.MONTH)
      val fromTime = calculateStartOfDay(fromDate)
      return createTimeRangeFromInstant(fromTime)
    }
  }

  /**
   * Time specification for X years ago from now, starting at the beginning of that day
   */
  data class YearsAgo(
    val years: Int,
  ) : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val currentDate = getCurrentLocalDate()
      val fromDate = currentDate.minus(years, DateTimeUnit.YEAR)
      val fromTime = calculateStartOfDay(fromDate)
      return createTimeRangeFromInstant(fromTime)
    }
  }

  /**
   * Time specification for the start of today (midnight in the system timezone)
   */
  data object StartOfToday : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val currentDate = getCurrentLocalDate()
      val todayStart = calculateStartOfDay(currentDate)
      return createTimeRangeFromInstant(todayStart)
    }
  }

  /**
   * Time specification for the start of yesterday (midnight yesterday in the system timezone)
   */
  data object StartOfYesterday : RelativePastTime {
    override fun toTimeRange(): DateFilterRange {
      val currentDate = getCurrentLocalDate()
      val yesterday = currentDate.minus(1, DateTimeUnit.DAY)
      val yesterdayStart = calculateStartOfDay(yesterday)
      return createTimeRangeFromInstant(yesterdayStart)
    }
  }
}
