package com.thorg.sla.data

import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.serialization.JsonUtil
import kotlinx.serialization.Serializable
import kotlin.time.Duration

@Serializable
data class ValidationPercentiles(
  val p90: Duration,
  val p50: Duration,
) : AsgardSerializable {
  override fun toJson(): String = JsonUtil.toJson(serializer(), this)
}
