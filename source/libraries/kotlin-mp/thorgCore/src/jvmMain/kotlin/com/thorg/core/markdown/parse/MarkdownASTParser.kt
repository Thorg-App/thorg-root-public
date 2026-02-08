package com.thorg.core.markdown.parse

import com.thorg.core.markdown.parse.data.MarkdownParsedAST
import com.thorg.core.markdown.parse.data.MarkdownSource

/** Responsible for parsing markdown into [MarkdownParsedAST].
 *
 *  Use [MarkdownASTParserProvider] to get instance of this interface. */
interface MarkdownASTParser {
  fun parseMarkdownIntoAST(
    markdown: String,
    markdownSource: MarkdownSource,
  ): MarkdownParsedAST
}
