package com.thorg.core.data.request

import com.asgard.core.data.DateFilterRange
import com.asgard.core.util.time.RelativePastTime
import kotlinx.serialization.Serializable

/**
 * Predefined time filters with declarative time specifications.
 * Each enum value declares its time range using the TimeSpec abstraction.
 */
@Serializable
enum class PredefinedTimeFilter(
  val relativePastTime: RelativePastTime,
) {
  SINCE_1_HOUR_AGO(RelativePastTime.hours(1)),
  SINCE_2_HOURS_AGO(RelativePastTime.hours(2)),
  SINCE_4_HOURS_AGO(RelativePastTime.hours(4)),
  SINCE_TODAY(RelativePastTime.startOfDay()),
  SINCE_YESTERDAY(RelativePastTime.startOfYesterday()),
  SINCE_1_WEEK_AGO(RelativePastTime.weeks(1)),
  SINCE_2_WEEKS_AGO(RelativePastTime.weeks(2)),
  SINCE_1_MONTH_AGO(RelativePastTime.months(1)),
  SINCE_2_MONTHS_AGO(RelativePastTime.months(2)),
  SINCE_3_MONTHS_AGO(RelativePastTime.months(3)),
  SINCE_6_MONTHS_AGO(RelativePastTime.months(6)),
  SINCE_1_YEAR_AGO(RelativePastTime.years(1)),
  SINCE_2_YEARS_AGO(RelativePastTime.years(2)),
  ;

  /**
   * Converts this predefined time filter to a DateFilterRange.
   * Uses the TimeSpec to calculate the actual date range.
   */
  fun toDateFilterRange(): DateFilterRange = relativePastTime.toTimeRange()
}
