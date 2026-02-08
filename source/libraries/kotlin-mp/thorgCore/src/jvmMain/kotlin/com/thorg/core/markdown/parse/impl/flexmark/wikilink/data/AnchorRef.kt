package com.thorg.core.markdown.parse.impl.flexmark.wikilink.data

import com.thorg.core.markdown.parse.data.Anchor
import com.vladsch.flexmark.util.sequence.BasedSequence

/**
 * Represents an anchor reference within a wiki link
 * Examples:
 * - [[link#anchor-ref]] - REGULAR anchor ref
 * - [[link#^block-ref]] - BLOCK anchor ref
 */
data class AnchorRef(
  val value: BasedSequence,
  val type: Anchor.Type = Anchor.Type.REGULAR,
) {
  override fun toString(): String = value.toString()
}
