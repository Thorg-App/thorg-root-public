package com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal

import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiEmbed
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiLink
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiNode
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiTag
import com.vladsch.flexmark.formatter.FormattingPhase
import com.vladsch.flexmark.formatter.MarkdownWriter
import com.vladsch.flexmark.formatter.NodeFormatter
import com.vladsch.flexmark.formatter.NodeFormatterContext
import com.vladsch.flexmark.formatter.NodeFormatterFactory
import com.vladsch.flexmark.formatter.NodeFormattingHandler
import com.vladsch.flexmark.formatter.PhasedNodeFormatter
import com.vladsch.flexmark.util.ast.Document
import com.vladsch.flexmark.util.data.DataHolder
import com.vladsch.flexmark.util.sequence.mappers.SpaceMapper

/**
 * Formatter for Thorg wiki nodes (WikiLink, WikiEmbed, WikiTag)
 * This handles the serialization of wiki nodes back to Markdown text.
 */
class ThorgWikiNodeFormatter(
  options: DataHolder?,
) : PhasedNodeFormatter {
  // Defining formatting phases similar to vanilla implementation
  companion object {
    val FORMATTING_PHASES =
      setOf(
        FormattingPhase.COLLECT,
        FormattingPhase.DOCUMENT_TOP,
      )
  }

  override fun getFormattingPhases(): Set<FormattingPhase> = FORMATTING_PHASES

  override fun getNodeFormattingHandlers(): Set<NodeFormattingHandler<*>> =
    setOf(
      NodeFormattingHandler(WikiLink::class.java, this::render),
      NodeFormattingHandler(WikiEmbed::class.java, this::render),
      NodeFormattingHandler(WikiTag::class.java, this::render),
    )

  override fun getNodeClasses(): Set<Class<*>> =
    setOf(
      WikiLink::class.java,
      WikiEmbed::class.java,
      WikiTag::class.java,
    )

  override fun renderDocument(
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
    document: Document,
    phase: FormattingPhase,
  ) {
    // Initialize any document-level state as needed
    // Similar to the vanilla implementation but simplified for our needs
  }

  // --- Rendering Logic ---

  private fun render(
    node: WikiLink,
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
  ) {
    renderWikiNodeBase(node, context, markdown)
  }

  private fun render(
    node: WikiEmbed,
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
  ) {
    renderWikiNodeBase(node, context, markdown)
  }

  // Separate renderer for WikiTag as its structure is simpler
  private fun render(
    node: WikiTag,
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
  ) {
    // Tags are just the '#' and the tag name in original markdown
    markdown.append(node.fullTagSequence)
  }

  // Common rendering logic for WikiLink and WikiEmbed
  private fun renderWikiNodeBase(
    node: WikiNode,
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
  ) {
    markdown.append(node.openingMarker)

    if (node.isLinkIsFirst) {
      // Obsidian style: [[link|alias]] or ![[link|alias]]
      renderLink(node, context, markdown)
      renderText(node, context, markdown)
    } else {
      // Dendron style: [[alias|link]] or ![[alias|link]]
      renderText(node, context, markdown)
      renderLink(node, context, markdown)
    }

    markdown.append(node.closingMarker)
  }

  private fun renderLink(
    node: WikiNode,
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
  ) {
    if (context.getFormatterOptions().rightMargin > 0) {
      // No wrapping of link text for fixed width output
      markdown.append(node.link.toMapped(SpaceMapper.toNonBreakSpace))
    } else {
      markdown.append(node.link)
    }
  }

  private fun renderText(
    node: WikiNode,
    context: NodeFormatterContext,
    markdown: MarkdownWriter,
  ) {
    if (node.textSeparatorMarker.isNotNull && node.alias.isNotNull) {
      if (node.isLinkIsFirst) {
        markdown.append(node.textSeparatorMarker)
      }

      // Append the alias/text part
      if (context.getFormatterOptions().rightMargin > 0) {
        // No wrapping of text for fixed width output
        markdown.append(node.alias.toMapped(SpaceMapper.toNonBreakSpace))
      } else {
        markdown.append(node.alias)
      }

      if (!node.isLinkIsFirst) {
        markdown.append(node.textSeparatorMarker)
      }
    }
  }

  // --- Factory ---
  class Factory : NodeFormatterFactory {
    override fun create(options: DataHolder): NodeFormatter = ThorgWikiNodeFormatter(options)
  }
}
