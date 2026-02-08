package com.thorg.core.markdown.parse

import com.asgard.core.out.OutFactory
import com.thorg.core.markdown.parse.data.WikiLinkStyle

interface MarkdownASTParserProvider {
  fun getMarkdownASTParser(wikiLinkStyle: WikiLinkStyle): MarkdownASTParser
}

fun createMarkdownASTParserProvider(outFactory: OutFactory): MarkdownASTParserProvider =
  MarkdownASTParserProviderImpl(
    outFactory = outFactory,
  )
