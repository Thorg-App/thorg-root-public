package com.thorg.core.markdown.parse.impl.flexmark.wikilink

import com.thorg.core.markdown.parse.data.WikiLinkStyle
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal.ThorgWikiNodeFormatter
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal.WikiLinkLinkRefProcessor
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal.WikiTagInlineParserExtension
import com.vladsch.flexmark.formatter.Formatter
import com.vladsch.flexmark.parser.Parser
import com.vladsch.flexmark.util.data.DataKey
import com.vladsch.flexmark.util.data.MutableDataHolder

/**
 * Extension for wikilinks
 *
 *
 * Create it with [.create] and then configure it on the builders
 *
 *
 * The parsed emoji shortcuts text regions are turned into [WikiLink] nodes.
 *
 * TODO: Rename to ThorgWikiLinkExtension.
 */
class ThorgWikiLinkExtension private constructor() :
  Parser.ParserExtension,
  Formatter.FormatterExtension {
    override fun parserOptions(options: MutableDataHolder) {
    }

    override fun extend(parserBuilder: Parser.Builder) {
      parserBuilder.linkRefProcessorFactory(WikiLinkLinkRefProcessor.Factory())
      // Register the custom inline parser for #tags
      parserBuilder.customInlineParserExtensionFactory(WikiTagInlineParserExtension.Factory())
    }

    override fun extend(formatterBuilder: Formatter.Builder) {
      // Register the node formatter for wiki nodes
      formatterBuilder.nodeFormatterFactory(ThorgWikiNodeFormatter.Factory())
    }

    /**
     * Required for implementing Formatter.FormatterExtension interface
     */
    override fun rendererOptions(options: MutableDataHolder) {
      // No renderer options needed for now
    }

    companion object {
      /**
       * See [WikiLinkStyle]
       * */
      val LINK_FIRST_SYNTAX: DataKey<Boolean> = DataKey("LINK_FIRST_SYNTAX", false)

      fun create(): ThorgWikiLinkExtension = ThorgWikiLinkExtension()
    }
  }
