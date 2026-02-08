package com.thorg.core.markdown.format.data

import com.thorg.core.data.core.Note
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import kotlin.jvm.JvmInline

/** Prompting use case: link creation. */
@JvmInline
value class Link(
  val value: String,
) {
  companion object {
    val DEFAULT_LINK_TYPE = ParsedNoteLink.Type.WIKI

    /** Is vaultLess is the opposite of
     * [Fully Qualified Note Name](thorg://notes/bciwunu0tizpfjz7y661o1l) */
    const val DEFAULT_IS_VAULT_LESS = true

    fun linkingToNote(
      note: Note,
      linkType: ParsedNoteLink.Type = DEFAULT_LINK_TYPE,
      isVaultLess: Boolean = DEFAULT_IS_VAULT_LESS,
    ): Link {
      val linkContent =
        LinkContent.linkingToNote(
          note,
          linkType,
          isVaultLess,
        )

      val value: String = linkType.prefix + linkContent.value + linkType.suffix

      return Link(value)
    }
  }
}
