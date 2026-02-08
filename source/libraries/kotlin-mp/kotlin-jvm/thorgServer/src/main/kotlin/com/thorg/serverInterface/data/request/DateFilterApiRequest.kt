package com.thorg.serverInterface.data.request

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.PredefinedTimeFilter
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * API request for date filtering that supports both predefined time filters and custom date ranges.
 * Uses java.time.Instant for Micronaut serialization compatibility.
 */
@Serializable
@Introspected
@Serdeable
data class DateFilterApiRequest(
  /**
   * A predefined time filter enum value (e.g., SINCE_YESTERDAY, SINCE_1_WEEK_AGO).
   * When set, this takes precedence over customRange.
   */
  val predefined: PredefinedTimeFilter? = null,
  /**
   * A custom date range with explicit from/to boundaries.
   * Only used when predefined is null.
   */
  val customRange: DateFilterRangeApiRequest? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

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
   * Converts this API request to the core DateFilter type.
   */
  fun toUIDateFilter(): DateFilter =
    DateFilter(
      predefined = predefined,
      customRange = customRange?.toUIDateFilterRange(),
    )
}
