package com.thorg.core.data.request

import com.asgard.core.data.DateFilterRange
import kotlinx.serialization.Serializable

/**
 * Represents a date filter that can be either a predefined time filter or a custom date range.
 * This provides a unified way to handle both declarative time filters and custom ranges.
 *
 * At time of creation only one can be set (we will fail otherwise).
 */
@Serializable
data class DateFilter(
  /**
   * A predefined time filter enum value (e.g., SINCE_YESTERDAY, SINCE_1_WEEK_AGO).
   */
  val predefined: PredefinedTimeFilter? = null,
  /**
   * A custom date range with explicit from/to boundaries.
   * Only used when predefined is null.
   */
  val customRange: DateFilterRange? = null,
) {
  init {
    // Ensure at least one filter type is specified
    require(predefined != null || customRange != null) {
      "Either predefined or customRange must be specified"
    }

    // Ensure only one filter type is specified
    require(!(predefined != null && customRange != null)) {
      "Cannot specify both predefined and customRange"
    }
  }

  /**
   * Converts this DateFilter to a DateFilterRange.
   * If predefined is set, it calculates the range based on the current time.
   * Otherwise, it returns the custom range.
   */
  fun toDateFilterRange(): DateFilterRange =
    when {
      predefined != null -> predefined.toDateFilterRange()
      customRange != null -> customRange
      else -> error("Invalid state: neither predefined nor customRange is set")
    }
}
