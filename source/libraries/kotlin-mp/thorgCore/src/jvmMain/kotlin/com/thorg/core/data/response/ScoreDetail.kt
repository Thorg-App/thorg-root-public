package com.thorg.core.data.response

import com.asgard.core.annotation.AnchorPoint
import kotlinx.serialization.Serializable

/** [scoreDetail](thorg://notes/5d5lpemz1se6ixyncs441x1) */
@AnchorPoint("anchor_point.aN0wVduSpUJjU9ZzzdmH8Lm8")
@Serializable
data class ScoreDetail(
  val score: Double,
  val matchType: MatchType,
)
