package com.thorg.core.markdown.parse.impl.flexmark.factory

import com.thorg.core.markdown.parse.data.WikiLinkStyle
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.ThorgWikiLinkExtension
import com.vladsch.flexmark.formatter.Formatter
import com.vladsch.flexmark.parser.Parser
import com.vladsch.flexmark.util.data.MutableDataSet
import com.vladsch.flexmark.util.data.SharedDataKeys

class FlexmarkFactory {
  fun parserWithWikiLinkExtension(wikiLinkStyle: WikiLinkStyle): Parser =
    Parser
      .builder(getOptions(wikiLinkStyle))
      .build()

  fun formatterWithWikiLinkExtension(wikiLinkStyle: WikiLinkStyle): Formatter =
    Formatter
      .builder(getOptions(wikiLinkStyle))
      .build()

  private fun getOptions(wikiLinkStyle: WikiLinkStyle): MutableDataSet =
    MutableDataSet().also {
      it.set(
        Parser.EXTENSIONS,
        listOf(
          ThorgWikiLinkExtension.create(),
        ),
      )

      // Set the link style (determines if link or alias comes first)
      it.set(ThorgWikiLinkExtension.LINK_FIRST_SYNTAX, wikiLinkStyle.isLinkFirst)

      setOptionsForBlankLines(it)
    }

  /**
   * https://github.com/vsch/flexmark-java/wiki/Markdown-Formatter
   * */
  private fun setOptionsForBlankLines(options: MutableDataSet) {
    options.set(SharedDataKeys.BLANK_LINES_IN_AST, true)

    // MAX_BLANK_LINES: default 2, maximum number of blank lines to keep in the file
    options.set(Formatter.MAX_BLANK_LINES, 2)

    // MAX_TRAILING_BLANK_LINES: default 1, maximum trailing blank lines in file
    options.set(Formatter.MAX_TRAILING_BLANK_LINES, 1)

    // BLOCK_QUOTE_BLANK_LINES: default true, add blank lines around block quotes
    options.set(Formatter.BLOCK_QUOTE_BLANK_LINES, true)

    // KEEP_HARD_LINE_BREAKS: default true, when false hard line breaks
    // are eliminated along with their EOL.
    options.set(Formatter.KEEP_HARD_LINE_BREAKS, true)

    // KEEP_SOFT_LINE_BREAKS: default true, when false soft line breaks are eliminated.
    // Allows to format markdown for processors that treat soft line breaks as hard line breaks.
    options.set(Formatter.KEEP_SOFT_LINE_BREAKS, true)
  }
}
