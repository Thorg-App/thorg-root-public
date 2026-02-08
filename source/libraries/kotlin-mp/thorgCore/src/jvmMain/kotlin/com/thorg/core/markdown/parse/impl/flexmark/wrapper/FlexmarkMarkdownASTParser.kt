package com.thorg.core.markdown.parse.impl.flexmark.wrapper

import com.asgard.core.out.OutFactory
import com.thorg.core.markdown.parse.MarkdownASTParser
import com.thorg.core.markdown.parse.data.MarkdownParsedAST
import com.thorg.core.markdown.parse.data.MarkdownSource
import com.thorg.core.markdown.parse.impl.flexmark.wrapper.data.FlexmarkMarkdownParsedAST
import com.vladsch.flexmark.parser.Parser

class FlexmarkMarkdownASTParser(
  outFactory: OutFactory,
  private val flexmarkParser: Parser,
) : MarkdownASTParser {
  private val out = outFactory.getOutForClass(FlexmarkMarkdownASTParser::class)

  override fun parseMarkdownIntoAST(
    markdown: String,
    markdownSource: MarkdownSource,
  ): MarkdownParsedAST {
    val flexmarkDocument = flexmarkParser.parse(markdown)

    return FlexmarkMarkdownParsedAST(
      flexmarkDocument = flexmarkDocument,
      markdownSource = markdownSource,
    )
  }
}
