package com.thorg.core.markdown.impl.flexmark.data.definition

import com.thorg.core.markdown.parse.data.WikiLinkStyle

data class Markdown(
  val dendron: String,
  /** For tests that do not use aliases the content should be the same. */
  val obsidian: String = dendron,
) {
  fun getMarkdown(style: WikiLinkStyle): String =
    when (style) {
      WikiLinkStyle.ALIAS_FIRST_DENDRON -> dendron
      WikiLinkStyle.LINK_FIRST_OBSIDIAN -> obsidian
    }
}
