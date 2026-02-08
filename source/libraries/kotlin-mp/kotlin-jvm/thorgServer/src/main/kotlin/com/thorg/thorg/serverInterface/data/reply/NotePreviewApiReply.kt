package com.thorg.thorg.serverInterface.data.reply

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardSerializable
import com.fasterxml.jackson.annotation.JsonInclude
import com.thorg.core.data.core.Note
import com.thorg.core.markdown.util.SimpleTruncationUtil
import com.thorg.server.ServerConstants
import com.thorg.thorg.server.util.nameUtil.ServerNameTruncator.truncateIfMaxLengthIsPresentNullOtherwise
import com.thorg.thorg.serverInterface.data.reply.addOn.NoteNameTruncationReplyAddOn
import io.micronaut.serde.annotation.Serdeable
import kotlinx.serialization.Serializable

/**
 * [NotePreviewApiReply](thorg://notes/mwt9oyu0n2wvfteoa1bq77s)
 *
 * Lighter note that doesn't carry the full Markdown.
 *
 * The use case is when we are doing note searches etc. when we don't need to send the full
 * Markdown of notes. (Especially important if we want to retrieve a larger number
 * of notes in a single call
 *  */
@Serializable
@AnchorPoint("anchor_point.KG1V5W8eocOUcQzZdndtEwrO")
@Serdeable
data class NotePreviewApiReply(
  /** ID of the note */
  val id: String,
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val parentIds: List<String>,
  /** Note name. (file name without the markdown extension) */
  val name: String,
  /** Absolute path to the vault.
   *  TODO: rename vaultPath */
  val vault: String,
  val isStub: Boolean,
  override val nameTruncated: String? = null,
  /**
   * Truncated markdown.
   *
   * "@JsonInclude(JsonInclude.Include.ALWAYS)" is used to ensure that markdown field is
   * sent even when the string is empty, otherwise micronaut was omitting it from JSON
   * response. Which was causing issues to create NoteReply object from JSON
   * as non-nullable field was null.
   * */
  @JsonInclude(JsonInclude.Include.ALWAYS)
  val truncatedMarkdown: String,
  val wasMarkdownTruncated: Boolean,
  /** TODO: we should always expect to have some title; reconsider nullability */
  val title: String? = null,
  val description: String? = null,
) : NoteNameTruncationReplyAddOn,
  AsgardSerializable {
  override fun toJson(): String = AsgardJson.toJson(serializer(), this)

  companion object Companion {
    suspend fun from(
      note: Note,
      previewConversionRequest: PreviewConversionRequest,
    ): NotePreviewApiReply {
      val truncationResult =
        SimpleTruncationUtil.truncateSimple(
          note.markdownContentRaw(),
          ServerConstants.NOTE_PREVIEW_TRUNCATE_AFTER_X_CHARS,
        )

      return NotePreviewApiReply(
        id = note.id,
        parentIds = note.parents().map { it.id },
        vault = note.vault.directory.path.absoluteNormalizedPathStr,
        isStub = note.isStub,
        name = note.noteNameOriginalCase,
        nameTruncated =
          truncateIfMaxLengthIsPresentNullOtherwise(
            previewConversionRequest.lengthForNoteNameTruncation,
            note,
          ),
        truncatedMarkdown = truncationResult.text,
        wasMarkdownTruncated = truncationResult.wasTruncated,
        title = note.title,
        description = note.description,
      )
    }

    /**
     * Creates a minimal [NotePreviewApiReply] for navigation purposes.
     *
     * Unlike [from], this is a non-suspend function that doesn't require
     * markdown truncation or name truncation. Use when you only need
     * basic note identification (id, vault, name) for navigation.
     *
     * @param note The note to convert
     * @param parentIds Pre-fetched parent IDs (to avoid suspend call)
     */
    fun fromMinimal(note: Note, parentIds: List<String>): NotePreviewApiReply =
      NotePreviewApiReply(
        id = note.id,
        parentIds = parentIds,
        vault = note.vault.directory.path.absoluteNormalizedPathStr,
        isStub = note.isStub,
        name = note.noteNameOriginalCase,
        nameTruncated = null,
        truncatedMarkdown = "",
        wasMarkdownTruncated = false,
        title = note.title,
        description = note.description,
      )
  }
}
