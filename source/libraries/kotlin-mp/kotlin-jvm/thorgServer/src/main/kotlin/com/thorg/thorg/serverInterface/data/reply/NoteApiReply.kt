package com.thorg.thorg.serverInterface.data.reply

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonInclude
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.getSingleAnchorPointOrNull
import com.thorg.core.data.response.ScoreDetail
import com.thorg.serverInterface.data.reply.ContextApiReply
import com.thorg.thorg.server.util.nameUtil.ServerNameTruncator
import com.thorg.thorg.serverInterface.data.reply.addOn.NoteNameTruncationReplyAddOn
import com.thorg.thorg.serverInterface.data.value.NameTruncationSize
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * [NoteApiReply](thorg://notes/ljsf6jmzhuxcg074xi7d4pi)
 *
 * API note.
 *
 *  This will be exposed from our server API, hence cannot be refactored as easily
 *  as [[com.thorg.core.data.Note]] interface. It should also be slimmed down to
 *  not carry duplicated information like Vault metadata besides the name/id of vault.
 *
 *  Note on Lack of frontmatter: there is an issue (due to polymorphism) attempting to deserialize,
 *  frontmatter with Serdeable as we dont have a use case for front matter in the API right now
 *  simplifying to just have key fields.
 *  */
@Serializable
@AnchorPoint("anchor_point.uvUKIa8H6OiTsDquND08FapG")
@Serdeable
data class NoteApiReply(
  /**
   * Absolute path to the vault.
   *
   * TODO: Rename vaultPath */
  val vault: String,

  val isStub: Boolean,
  /**
   * [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq)
   * */
  val name: String,
  override val nameTruncated: String?,
  /**
   * Raw markdown content of the note, without the front matter.
   *
   * "@JsonInclude(JsonInclude.Include.ALWAYS)" is used to ensure that markdown field is
   * sent even when the string is empty, otherwise micronaut was omitting it from JSON
   * response. Which was causing issues to create NoteReply object from JSON
   * as non-nullable field was null.
   * */
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val md: String,
  /** Front matter of the note */
  val id: String,
  /** TODO: we should always expect to have some title; reconsider nullability */
  val title: String? = null,
  val description: String? = null,
  val anchorPoint: String? = null,
  val context: ContextApiReply?,
) : NoteNameTruncationReplyAddOn,
  AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    fun from(
      note: Note,
      scoreDetail: ScoreDetail? = null,
      nameTruncationSize: NameTruncationSize? = null,
    ): NoteApiReply =
      NoteApiReply(
        vault = note.vault.directory.path.absoluteNormalizedPathStr,
        name = note.noteNameOriginalCase,
        nameTruncated =
          ServerNameTruncator.truncateIfMaxLengthIsPresentNullOtherwise(
            nameTruncationSize,
            note,
          ),
        anchorPoint = note.frontMatter.getSingleAnchorPointOrNull(),
        isStub = note.isStub,
        md = note.markdownContentRaw(),
        id = note.id,
        title = note.title,
        description = note.description,
        context = ContextApiReply.from(note.context()),
      )
  }
}
