package com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal

import com.thorg.core.markdown.parse.impl.flexmark.wikilink.ThorgWikiLinkExtension
import com.vladsch.flexmark.util.data.DataHolder

class WikiLinkOptions(
  options: DataHolder?,
) {
  val linkFirstSyntax: Boolean = ThorgWikiLinkExtension.LINK_FIRST_SYNTAX[options]
}
