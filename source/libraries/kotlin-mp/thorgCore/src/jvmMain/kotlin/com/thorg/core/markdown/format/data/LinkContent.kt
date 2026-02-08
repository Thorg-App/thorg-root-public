package com.thorg.core.markdown.format.data

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.util.verify
import com.thorg.core.Constants.Markdown.TAG_NOTES_NAME_PREFIX
import com.thorg.core.data.core.Note
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import kotlin.jvm.JvmInline

/**
 * Encapsulates the content of a link.
 *
 * [[link-1]] -> `link-1`
 * [[vault/link-1]] -> `vault/link-1`
 * #some-tag -> `some-tag`
 *
 * Prompting use case: Link creation
 * */
@JvmInline
value class LinkContent(
  val value: String,
) {
  companion object {
    fun linkingToNote(
      note: Note,
      linkType: ParsedNoteLink.Type,
      isVaultLess: Boolean,
    ): LinkContent =
      when (linkType) {
        ParsedNoteLink.Type.WIKI,
        ParsedNoteLink.Type.EMBED,
        ParsedNoteLink.Type.EMBED_DESCENDENTS,
        ParsedNoteLink.Type.EMBED_CHILDREN,
        -> {
          linkingToNoteNonTag(note, isVaultLess)
        }

        ParsedNoteLink.Type.TAG -> {
          linkingToNoteTag(note, isVaultLess)
        }
      }

    private fun linkingToNoteNonTag(
      note: Note,
      isVaultLess: Boolean,
    ): LinkContent {
      val vaultPrefix = if (isVaultLess) "" else note.vault.name + "/"

      return LinkContent(vaultPrefix + note.noteNameOriginalCase)
    }

    /** Tag has special processing */
    private fun linkingToNoteTag(
      note: Note,
      isVaultLess: Boolean,
    ): LinkContent {
      verify(isVaultLess) {
        MessageWithValues(
          "Cannot create a fully qualified (includes vault) link as a tag, use wiki type link instead",
          note.toVal("target-note"),
        )
      }

      verify(note.noteNameLowercase.startsWith(TAG_NOTES_NAME_PREFIX)) {
        MessageWithValues(
          "Cannot create a tag link to a note that does not start with $TAG_NOTES_NAME_PREFIX",
          note.toVal("target-note"),
        )
      }

      return LinkContent(
        value = note.noteNameOriginalCase.removePrefix(TAG_NOTES_NAME_PREFIX),
      )
    }
  }
}
