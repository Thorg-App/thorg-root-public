@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.data

import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class DateFilterRange(
  /** Optional: from filter, the date should be greater than or equal to
   *  this value when this value is specified. */
  @Contextual val fromInclusive: Instant?,
  /** Optional: to filter, the date should be less than or equal to this
   *  value when this value is specified. */
  @Contextual val toInclusive: Instant?,
)
