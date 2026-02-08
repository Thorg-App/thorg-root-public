package com.thorg.core.markdown.parse.impl.flexmark.wrapper.data

import com.thorg.core.markdown.parse.data.MarkdownParsedAST
import com.thorg.core.markdown.parse.data.MarkdownSource
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.markdown.parse.impl.flexmark.extensions.getWikiNodes
import com.thorg.core.markdown.parse.impl.flexmark.extensions.toParsedLink
import com.vladsch.flexmark.util.ast.Document

class FlexmarkMarkdownParsedAST(
  private val flexmarkDocument: Document,
  override val markdownSource: MarkdownSource,
) : MarkdownParsedAST {
  override fun getLinks(): List<ParsedNoteLink> =
    flexmarkDocument.getWikiNodes().map {
      it.toParsedLink()
    }
}
