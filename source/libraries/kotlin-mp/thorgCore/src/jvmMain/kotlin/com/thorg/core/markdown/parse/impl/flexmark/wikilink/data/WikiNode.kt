package com.thorg.core.markdown.parse.impl.flexmark.wikilink.data

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.thorg.core.markdown.parse.data.Anchor
import com.vladsch.flexmark.ast.LinkRefDerived
import com.vladsch.flexmark.util.ast.DoNotDecorate
import com.vladsch.flexmark.util.ast.Node
import com.vladsch.flexmark.util.ast.NodeVisitor
import com.vladsch.flexmark.util.ast.TextContainer
import com.vladsch.flexmark.util.sequence.BasedSequence
import com.vladsch.flexmark.util.sequence.Escaping
import com.vladsch.flexmark.util.sequence.ReplacedTextMapper
import com.vladsch.flexmark.util.sequence.builder.ISequenceBuilder

@LLMAssisted([LLMModel.Gemini_2_5])
sealed class WikiNode :
  Node,
  DoNotDecorate,
  TextContainer,
  LinkRefDerived {
  var openingMarker: BasedSequence = BasedSequence.NULL

  /**
   * [[link-1#header-1]] -> link-1#header-1
   * [[alias-1|link-1#header-1]] -> link-1#header-1
   * */
  var link: BasedSequence = BasedSequence.NULL
    protected set

  /**
   * [[dendron://vault-1/note-1]] -> dendron://
   */
  var prefix: BasedSequence = BasedSequence.NULL

  /**
   * [[link-1#header-1]] -> link-1
   * [[dir-1/path/some-note#anchor]] -> dir-1/path/some-note
   * [[dendron://otherVault/note.name]] -> otherVault/note.name
   * */
  var pageRef: BasedSequence = BasedSequence.NULL
  var anchorMarker: BasedSequence = BasedSequence.NULL

  /**
   *  [[link-1#header-1]] -> header-1 */
  var anchorRef: AnchorRef? = null
  var textSeparatorMarker: BasedSequence = BasedSequence.NULL

  /**
   *  [[alias-1|link-1]] -> alias-1 */
  var alias: BasedSequence = BasedSequence.NULL
  var closingMarker: BasedSequence = BasedSequence.NULL
  val isLinkIsFirst: Boolean

  override fun getSegments(): Array<BasedSequence> {
    val anchorValue = anchorRef?.value ?: BasedSequence.NULL

    return if (isLinkIsFirst) {
      arrayOf(
        openingMarker,
        link,
        prefix,
        pageRef,
        anchorMarker,
        anchorValue,
        textSeparatorMarker,
        alias,
        closingMarker,
      )
    } else {
      arrayOf(
        openingMarker,
        alias,
        textSeparatorMarker,
        link,
        prefix,
        pageRef,
        anchorMarker,
        anchorValue,
        closingMarker,
      )
    }
  }

  private fun addSegmentSpanIfNotNull(
    out: StringBuilder,
    sequence: BasedSequence,
    name: String,
  ) {
    if (sequence.isNotNull) segmentSpanChars(out, sequence, name)
  }

  private fun addAnchorRefSegmentSpanIfNotNull(
    out: StringBuilder,
    anchorRef: AnchorRef?,
    name: String,
  ) {
    if (anchorRef != null && anchorRef.value.isNotNull) segmentSpanChars(out, anchorRef.value, name)
  }

  override fun getAstExtra(out: StringBuilder) {
    segmentSpanChars(out, openingMarker, "linkOpen")

    if (isLinkIsFirst) {
      // [[link|alias]] - Obsidian style
      segmentSpanChars(out, alias, "text")
      segmentSpanChars(out, textSeparatorMarker, "textSep")
      segmentSpanChars(out, link, "link")
    } else {
      // [[alias|link]] - Dendron style
      segmentSpanChars(out, link, "link")
      segmentSpanChars(out, textSeparatorMarker, "textSep")
      segmentSpanChars(out, alias, "text")
    }

    // Common parts for both styles
    addSegmentSpanIfNotNull(out, prefix, "prefix")
    addSegmentSpanIfNotNull(out, pageRef, "pageRef")
    addSegmentSpanIfNotNull(out, anchorMarker, "anchorMarker")
    addAnchorRefSegmentSpanIfNotNull(out, anchorRef, "anchorRef")

    segmentSpanChars(out, closingMarker, "linkClose")
  }

  constructor(linkIsFirst: Boolean) {
    this.isLinkIsFirst = linkIsFirst
  }

  /**
   * @return true if this node will be rendered as text because it depends on a reference which is not defined.
   */
  override fun isTentative(): Boolean = false

  constructor(
    chars: BasedSequence,
    linkIsFirst: Boolean,
    allowAnchors: Boolean,
  ) : super(chars) {
    this.isLinkIsFirst = linkIsFirst
    setLinkChars(chars, allowAnchors)
  }

  private data class ParsedLinkParts(
    val pageRef: BasedSequence,
    val anchorMarker: BasedSequence,
    val anchorRef: AnchorRef?,
  )

  private fun parsePageAndAnchor(
    linkSequence: BasedSequence,
    allowAnchors: Boolean,
  ): ParsedLinkParts {
    if (!allowAnchors) {
      return ParsedLinkParts(linkSequence, BasedSequence.NULL, null)
    }

    val pos = linkSequence.indexOf('#', 0)

    if (pos < 0) {
      return ParsedLinkParts(linkSequence, BasedSequence.NULL, null)
    }

    val pageRef = linkSequence.subSequence(0, pos)
    val anchorMarker = linkSequence.subSequence(pos, pos + 1)
    val anchorValue = linkSequence.subSequence(pos + 1)

    // Determine if this is a block anchor reference (starting with ^)
    val anchorRef =
      if (anchorValue.isNotEmpty && anchorValue[0] == '^') {
        // For block anchors, strip the ^ prefix and store only the ID part
        val blockId = anchorValue.subSequence(1, anchorValue.length)
        AnchorRef(blockId, Anchor.Type.BLOCK)
      } else {
        AnchorRef(anchorValue, Anchor.Type.REGULAR)
      }

    return ParsedLinkParts(pageRef, anchorMarker, anchorRef)
  }

  private fun findSeparatorPosition(
    linkChars: BasedSequence,
    initialPos: Int,
    findFunction: (BasedSequence, Char, Int) -> Int,
  ): Int {
    var pos = initialPos

    pos = findFunction(linkChars, SEPARATOR_CHAR, pos)

    return pos
  }

  fun setLink(
    linkChars: BasedSequence,
    allowAnchors: Boolean,
  ) {
    // Store the full link
    this.link = linkChars

    // Check for dendron:// prefix
    val dendronPrefix = "dendron://"
    if (linkChars.startsWith(dendronPrefix)) {
      val prefixEnd = dendronPrefix.length
      this.prefix = linkChars.subSequence(0, prefixEnd)

      // Get the content after the prefix (vault/path part)
      val linkWithoutPrefix = linkChars.subSequence(prefixEnd)

      // Handle anchor if present
      val parsedParts = parsePageAndAnchor(linkWithoutPrefix, allowAnchors)
      this.pageRef = parsedParts.pageRef
      this.anchorMarker = parsedParts.anchorMarker
      this.anchorRef = parsedParts.anchorRef
    } else {
      val parsedParts = parsePageAndAnchor(linkChars, allowAnchors)
      this.pageRef = parsedParts.pageRef
      this.anchorMarker = parsedParts.anchorMarker
      this.anchorRef = parsedParts.anchorRef
    }
  }

  fun setLinkChars(
    linkChars: BasedSequence,
    allowAnchors: Boolean,
  ) {
    val length = linkChars.length
    val start = if (this is WikiEmbed) 3 else 2
    openingMarker = linkChars.subSequence(0, start)
    closingMarker = linkChars.subSequence(length - 2, length)

    val pos =
      if (isLinkIsFirst) {
        // Search from end to beginning for '|' for Obsidian style links
        findSeparatorPosition(
          linkChars,
          linkChars.length - 2,
          { seq, char, searchPos -> seq.lastIndexOf(char, searchPos) },
        )
      } else {
        // Search from beginning to end for '|' for Dendron style links
        findSeparatorPosition(
          linkChars,
          -1,
          { seq, char, searchPos -> seq.indexOf(char, searchPos + 1) },
        )
      }

    val link: BasedSequence
    if (pos < 0) {
      link = linkChars.subSequence(start, length - 2)
    } else {
      textSeparatorMarker = linkChars.subSequence(pos, pos + 1)
      if (isLinkIsFirst) {
        // [[link|alias]] - Obsidian style
        link = linkChars.subSequence(start, pos)
        alias = linkChars.subSequence(pos + 1, length - 2)
      } else {
        // [[alias|link]] - Dendron style
        alias = linkChars.subSequence(start, pos)
        link = linkChars.subSequence(pos + 1, length - 2)
      }
    }

    setLink(link, allowAnchors)
  }

  override fun collectText(
    out: ISequenceBuilder<out ISequenceBuilder<*, BasedSequence?>?, BasedSequence?>,
    flags: Int,
    nodeVisitor: NodeVisitor,
  ): Boolean {
    val urlType = flags and TextContainer.F_LINK_TEXT_TYPE

    val text =
      when (urlType) {
        TextContainer.F_LINK_PAGE_REF -> pageRef

        TextContainer.F_LINK_ANCHOR -> anchorRef?.value ?: BasedSequence.NULL

        TextContainer.F_LINK_URL -> link

        TextContainer.F_LINK_NODE_TEXT -> BasedSequence.NULL

        // not used
        TextContainer.F_LINK_TEXT -> return true

        else -> return true
      }

    if (urlType == TextContainer.F_LINK_NODE_TEXT) {
      out.append(chars)
    } else {
      val textMapper = ReplacedTextMapper(text)
      val unescaped = Escaping.unescape(text, textMapper)
      out.append(unescaped)
    }

    return false
  }

  companion object {
    const val SEPARATOR_CHAR: Char = '|'
  }
}
