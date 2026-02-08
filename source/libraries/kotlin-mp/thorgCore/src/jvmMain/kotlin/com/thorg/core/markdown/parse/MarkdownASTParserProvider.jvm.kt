package com.thorg.core.markdown.parse

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.out.OutFactory
import com.thorg.core.markdown.parse.data.WikiLinkStyle
import com.thorg.core.markdown.parse.impl.flexmark.factory.FlexmarkFactory
import com.thorg.core.markdown.parse.impl.flexmark.wrapper.FlexmarkMarkdownASTParser

@ThreadSafe(
  "Thread safe as race condition will just create 2nd equivalent parser " +
    "and the first parser would get garbage collected",
)
class MarkdownASTParserProviderImpl(
  private val outFactory: OutFactory,
) : MarkdownASTParserProvider {
  private val parserMap: MutableMap<ParserType, MarkdownASTParser> = mutableMapOf()
  private val flexmarkFactory = FlexmarkFactory()

  // Note: not synchronized, as if multiple threads come in at the same time we will
  // just create 2 equivalent parsers, and the 2nd on will be garbage collected.
  override fun getMarkdownASTParser(wikiLinkStyle: WikiLinkStyle): MarkdownASTParser =
    parserMap.getOrPut(
      ParserType(wikiLinkStyle),
    ) {
      createParser(wikiLinkStyle)
    }

  private fun createParser(wikiLinkStyle: WikiLinkStyle): FlexmarkMarkdownASTParser {
    val flexmarkParser = flexmarkFactory.parserWithWikiLinkExtension(wikiLinkStyle)

    return FlexmarkMarkdownASTParser(
      outFactory = outFactory,
      flexmarkParser = flexmarkParser,
    )
  }
}
