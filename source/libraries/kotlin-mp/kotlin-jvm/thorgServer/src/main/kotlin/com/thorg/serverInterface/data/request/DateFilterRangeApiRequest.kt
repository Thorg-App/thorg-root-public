@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.serverInterface.data.request

import com.asgard.core.data.DateFilterRange
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import io.micronaut.core.annotation.Introspected
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import java.time.Instant

/** Motivation for type choice of java.time.Instant rather than kotlin.time.Instant
 *  in this class: kotlin.time.Instant doesn't play nice with micronaut serialization. */
@Serializable
@Introspected
@Serdeable
data class DateFilterRangeApiRequest(
  /** Optional: from filter, the date should be greater than or equal to
   *  this value when this value is specified. */
  @Contextual val fromInclusive: Instant?,
  /** Optional: to filter, the date should be less than or equal to this
   *  value when this value is specified. */
  @Contextual val toInclusive: Instant?,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  fun toUIDateFilterRange(): DateFilterRange =
    DateFilterRange(
      fromInclusive = toKotlinInstant(this.fromInclusive),
      toInclusive = toKotlinInstant(this.toInclusive),
    )

  @OptIn(kotlin.time.ExperimentalTime::class)
  private fun toKotlinInstant(instant: Instant?): kotlin.time.Instant? {
    if (instant != null) {
      return kotlin.time.Instant.fromEpochMilliseconds(instant.toEpochMilli())
    }
    return null
  }
}
