package com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.thorg.core.markdown.parse.impl.flexmark.extensions.containsNewLine
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiEmbed
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiLink
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiNode
import com.vladsch.flexmark.parser.LinkRefProcessor
import com.vladsch.flexmark.parser.LinkRefProcessorFactory
import com.vladsch.flexmark.util.ast.Document
import com.vladsch.flexmark.util.ast.Node
import com.vladsch.flexmark.util.data.DataHolder
import com.vladsch.flexmark.util.sequence.BasedSequence

@VibedIn(LLMModel.Gemini_2_5)
@LLMAssisted([LLMModel.Gemini_2_5])
class WikiLinkLinkRefProcessor(
  document: Document?,
) : LinkRefProcessor {
  private val options = WikiLinkOptions(document)

  override fun getWantExclamationPrefix(): Boolean = true

  override fun getBracketNestingLevel(): Int = BRACKET_NESTING_LEVEL

  override fun isMatch(nodeChars: BasedSequence): Boolean {
    val length = nodeChars.length
    var startsWithValidDelimiters = false
    var endsWithValidDelimiters = false
    var contentStartIndex = -1
    var contentEndIndex = -1

    if (length >= 5 && nodeChars[0] == '!' && nodeChars[1] == '[' && nodeChars[2] == '[') {
      // Check for ![[...]]
      startsWithValidDelimiters = true
      endsWithValidDelimiters = nodeChars.endCharAt(1) == ']' && nodeChars.endCharAt(2) == ']'
      contentStartIndex = 3
      contentEndIndex = length - 2
    } else if (length >= 4 && nodeChars[0] == '[' && nodeChars[1] == '[') {
      // Check for [[...]] even if imageLinks is true (as [[...]] is always valid)
      startsWithValidDelimiters = true
      endsWithValidDelimiters = nodeChars.endCharAt(1) == ']' && nodeChars.endCharAt(2) == ']'
      contentStartIndex = 2
      contentEndIndex = length - 2
    }

    // Basic structural match?
    val basicMatch = startsWithValidDelimiters && endsWithValidDelimiters
    if (!basicMatch) {
      return false
    }

    val content = nodeChars.subSequence(contentStartIndex, contentEndIndex)
    if (content.isBlank) {
      return false
    }

    if (content.containsNewLine()) {
      return false
    }

    return true
  }

  /**
   * Simplified implementation that doesn't use ALLOW_INLINES.
   * Simply returns the text as-is without considering inline formatting.
   */
  override fun adjustInlineText(
    document: Document,
    node: Node,
  ): BasedSequence {
    assert(node is WikiNode)
    val wikiNode = node as WikiNode
    return wikiNode.alias.ifNull(wikiNode.link)
  }

  /**
   * Simplified implementation that doesn't use ALLOW_INLINES.
   * Always returns false, meaning inlines are never allowed.
   */
  override fun allowDelimiters(
    chars: BasedSequence,
    document: Document,
    node: Node,
  ): Boolean = false

  /**
   * Simplified implementation that doesn't use ALLOW_INLINES.
   * This is a no-op as we don't need to update node elements.
   */
  override fun updateNodeElements(
    document: Document,
    node: Node,
  ) {
    // No operation needed
  }

  override fun createNode(nodeChars: BasedSequence): Node =
    if (nodeChars.firstChar() == '!') {
      WikiEmbed(nodeChars, options.linkFirstSyntax, true)
    } else {
      WikiLink(nodeChars, options.linkFirstSyntax, true)
    }

  class Factory : LinkRefProcessorFactory {
    override fun apply(document: Document): LinkRefProcessor = WikiLinkLinkRefProcessor(document)

    /**
     * For powering embeds
     *
     * ```
     * ![[]]
     * ```
     */
    override fun getWantExclamationPrefix(options: DataHolder): Boolean = true

    override fun getBracketNestingLevel(options: DataHolder): Int = BRACKET_NESTING_LEVEL
  }

  companion object {
    const val BRACKET_NESTING_LEVEL: Int = 1
  }
}
