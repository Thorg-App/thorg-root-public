package com.thorg.core.markdown.parse.impl.flexmark.wikilink.data

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.thorg.core.Constants
import com.vladsch.flexmark.util.sequence.BasedSequence
import com.vladsch.flexmark.util.sequence.PrefixedSubSequence

/**
 * Represents a tag link node, like #my-tag.
 * Interpreted similarly to [[#my-tag|tags.my-tag]].
 */
@LLMAssisted([LLMModel.Gemini_2_5])
class WikiTag(
  val tagNameOnlySequence: BasedSequence, // e.g., "my-tag"
  val fullTagSequence: BasedSequence, // e.g., "#my-tag"
  val displayTagSequence: BasedSequence = fullTagSequence, // Optional: for display (might differ from fullTagSequence if there's trailing punctuation)
) : WikiNode(false) { // linkIsFirst is false, like Dendron

  val tagName: BasedSequence = tagNameOnlySequence // The raw tag name without '#'

  init {
    // Set the primary sequence for the node to the full original matched text (e.g., "#my-tag")
    this.chars = fullTagSequence

    // Set the core components based on the passed sequences
    this.openingMarker = fullTagSequence.subSequence(0, 1) // The '#' character

    // --- Derive link components based on Dendron spec interpretation ---

    // Alias is the displayed text, which is the full tag including '#' (e.g., "#my-tag")
    // Use the displayTagSequence which may have trailing dots removed for display purposes
    this.alias = displayTagSequence

    // Link is the target note path (e.g., "tags.my-tag")
    // Use PrefixedSubSequence to avoid allocating a new String if possible.
    this.link = PrefixedSubSequence.prefixOf(Constants.Markdown.TAG_NOTES_NAME_PREFIX, tagNameOnlySequence)

    // PageRef is the link without any anchor (same as link for tags)
    this.pageRef = this.link

    // --- Set remaining WikiNode fields (mostly null/empty for tags) ---
    this.anchorRef = null
    this.anchorMarker = BasedSequence.NULL
    this.textSeparatorMarker = BasedSequence.NULL // No '|' separator
    this.closingMarker = BasedSequence.NULL // No closing marker for tags
    this.prefix = BasedSequence.NULL // No "dendron://" prefix
  }

  // Override segments to reflect the tag structure, although it might not be strictly necessary
  // if rendering is handled separately or not needed for this node type.
  override fun getSegments(): Array<BasedSequence> =
    arrayOf(
      openingMarker, // '#'
      alias, // '#tagName' (treated as alias)
      link, // 'tags.tagName' (actual link target)
      pageRef, // 'tags.tagName'
      // Other segments are NULL/empty
    )

  // Override AST extra for debugging if needed
  override fun getAstExtra(out: StringBuilder) {
    segmentSpanChars(out, openingMarker, "tagOpen")
    segmentSpanChars(out, tagName, "tagName")
    segmentSpanChars(out, alias, "alias")
    segmentSpanChars(out, link, "link")
    segmentSpanChars(out, pageRef, "pageRef")
  }
}
