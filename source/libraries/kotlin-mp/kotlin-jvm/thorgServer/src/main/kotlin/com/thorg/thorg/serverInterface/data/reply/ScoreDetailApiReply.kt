package com.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.response.MatchType
import com.thorg.core.data.response.ScoreDetail
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class ScoreDetailApiReply(
  val score: Double,
  val matchType: MatchType,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    fun from(scoreDetail: ScoreDetail): ScoreDetailApiReply =
      ScoreDetailApiReply(
        scoreDetail.score,
        scoreDetail.matchType,
      )
  }
}
