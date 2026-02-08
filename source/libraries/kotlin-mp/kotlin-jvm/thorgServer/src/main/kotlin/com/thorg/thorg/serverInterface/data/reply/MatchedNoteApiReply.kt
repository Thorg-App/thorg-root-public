package com.thorg.thorg.serverInterface.data.reply

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.getSingleAnchorPointOrNull
import com.thorg.core.data.response.ScoreDetail
import com.thorg.serverInterface.data.reply.ContextApiReply
import com.thorg.serverInterface.data.reply.ScoreDetailApiReply
import com.thorg.thorg.server.util.nameUtil.ServerNameTruncator
import com.thorg.thorg.serverInterface.data.value.NameTruncationSize
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

@Serializable
@Serdeable
data class MatchedNoteApiReply(
  val note: NoteApiReply,
  /** Optional: Match score when note is found by search queries to signal
   *  how well it matched the query. */
  val matchScore: ScoreDetailApiReply? = null,
) : AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    fun from(
      note: Note,
      scoreDetail: ScoreDetail? = null,
      nameTruncationSize: NameTruncationSize? = null,
    ): MatchedNoteApiReply =
      MatchedNoteApiReply(
        note =
          NoteApiReply(
            vault = note.vault.directory.path.absoluteNormalizedPathStr,
            name = note.noteNameOriginalCase,
            anchorPoint = note.frontMatter.getSingleAnchorPointOrNull(),
            nameTruncated =
              ServerNameTruncator.truncateIfMaxLengthIsPresentNullOtherwise(
                nameTruncationSize,
                note,
              ),
            isStub = note.isStub,
            md = note.markdownContentRaw(),
            id = note.id,
            title = note.title,
            description = note.description,
            context = ContextApiReply.from(note.context()),
          ),
        matchScore = scoreDetail?.let { ScoreDetailApiReply.from(it) },
      )
  }
}
