package com.thorg.core.markdown.shallowParse.data

import com.asgard.core.file.File

/**
 * Motivation for creation of this class: is when we receive an event for file modification for a file
 * that gets deleted when we attempt to parse. Hence, we want to handle being able to attempt to
 * parse a file that was already deleted. */
data class ShallowParsedResult<TMetadata>(
  val file: File,
  val metadata: TMetadata,
  private val noteAndMetadata: NoteAndMetadata<TMetadata>? = null,
  val status: ShallowParseStatus,
) {
  companion object {
    fun <TMetadata> nonMarkdown(
      file: File,
      metadata: TMetadata,
    ): ShallowParsedResult<TMetadata> =
      ShallowParsedResult<TMetadata>(
        file = file,
        metadata = metadata,
        noteAndMetadata = null,
        status = ShallowParseStatus.NotMarkdownFile,
      )

    fun <TMetadata> parsed(
      file: File,
      noteAndMetadata: NoteAndMetadata<TMetadata>,
    ): ShallowParsedResult<TMetadata> =
      ShallowParsedResult(
        file = file,
        metadata = noteAndMetadata.metadata,
        noteAndMetadata = noteAndMetadata,
        status = ShallowParseStatus.ShallowParseSuccess,
      )

    /**
     * Edge case that this account for:
     *
     * - [Edge-Case: file-change-event-received-but-file-deleted-by-the-time-we-parse](thorg://notes/80acj1at1t8q3tgtm4zbg7g)
     * */
    fun <TMetadata> missing(
      file: File,
      metadata: TMetadata,
    ): ShallowParsedResult<TMetadata> =
      ShallowParsedResult(
        file = file,
        metadata = metadata,
        noteAndMetadata = null,
        status = ShallowParseStatus.FileMissing,
      )

    /**
     * Edge cases that we want to handle with this:
     *
     * - [Edge-case: Frontmatter empty-at-parse for note that had frontmatter (during endurance testing)](thorg://notes/oitlf6u7kpvayqbtq5u4u0b)*/
    fun <TMetadata> nonParseable(
      file: File,
      metadata: TMetadata,
      shallowParseStatus: ShallowParseStatus,
    ): ShallowParsedResult<TMetadata> {
      require(shallowParseStatus != ShallowParseStatus.FileMissing) {
        "For file missing case, use ShallowParsedResult.missing() factory method."
      }

      return ShallowParsedResult(
        file = file,
        metadata = metadata,
        noteAndMetadata = null,
        status = shallowParseStatus,
      )
    }
  }

  fun getNoteAndMetadata(): NoteAndMetadata<TMetadata> = noteAndMetadata ?: throw IllegalStateException("NoteAndMetadata is not available.")
}
