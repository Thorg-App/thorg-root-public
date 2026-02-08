package com.thorg.core.markdown.parse.impl.flexmark.extensions

import com.thorg.core.markdown.parse.data.*
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.*

/**
 * Converts a parsed WikiNode from Flexmark into its corresponding UnresolvedLink representation.
 * This function requires WikiNode to be a sealed class to ensure all subtypes are handled.
 */
fun WikiNode.toParsedLink(): ParsedNoteLink {
  // Using 'when' as an expression forces compile-time exhaustiveness checks
  // because WikiNode is sealed.
  val pageRef = this.pageRef.toString()
  val alias = this.alias.toNonEmptyStringOrNull()
  val location =
    Location(
      this.chars.startOffset,
      this.chars.endOffset,
    )

  val type =
    when (this) {
      is WikiLink -> ParsedNoteLink.Type.WIKI
      is WikiEmbed -> ParsedNoteLink.Type.EMBED
      is WikiTag -> ParsedNoteLink.Type.TAG
      is WikiEmbedChildren -> ParsedNoteLink.Type.EMBED_CHILDREN
      is WikiEmbedDescendents -> ParsedNoteLink.Type.EMBED_DESCENDENTS
    }

  return ParsedNoteLink(
    type = type,
    pointsToAnchorlessLowercase = PointsToAnchorlessLowercase(pageRef.lowercase()),
    alias = alias,
    location = location,
    anchor = getAnchor(),
  )
}

private fun WikiNode.getAnchor(): Anchor? {
  val anchorRef = this.anchorRef

  val anchor =
    if (anchorRef != null) {
      Anchor(
        value = anchorRef.value.toString(),
        type = anchorRef.type,
      )
    } else {
      null
    }

  return anchor
}
