package com.thorg.core.data.response

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import kotlinx.serialization.Serializable

@AnchorPoint("anchor_point.Tq7pdJWwisNsqVrn9a5pQc2D")
@Serializable
data class SearchResult(
  val note: Note,
  val score: ScoreDetail,
)
