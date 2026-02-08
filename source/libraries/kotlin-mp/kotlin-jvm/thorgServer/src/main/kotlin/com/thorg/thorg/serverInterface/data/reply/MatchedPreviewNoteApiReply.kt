package com.thorg.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Note
import com.thorg.core.data.response.ScoreDetail
import com.thorg.serverInterface.data.reply.ScoreDetailApiReply
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class MatchedPreviewNoteApiReply(
  val preview: NotePreviewApiReply,
  /** Optional: Match score when note is found by search queries to signal
   *  how well it matched the query. */
  val matchScore: ScoreDetailApiReply? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    suspend fun from(
      note: Note,
      scoreDetail: ScoreDetail? = null,
      previewConversionRequest: PreviewConversionRequest,
    ): MatchedPreviewNoteApiReply =
      MatchedPreviewNoteApiReply(
        preview = NotePreviewApiReply.from(note, previewConversionRequest),
        matchScore = scoreDetail?.let { ScoreDetailApiReply.from(it) },
      )
  }
}
