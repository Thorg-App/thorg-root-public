package com.thorg.core.markdown.parse.impl.flexmark.wikilink.data

import com.vladsch.flexmark.util.sequence.BasedSequence

/** Represents a transcluded note/or embeddable children of note.
 *
 *  TODO: Not yet parsed.
 *  */
class WikiEmbedChildren(
  chars: BasedSequence,
  linkIsFirst: Boolean,
  allowAnchors: Boolean,
) : WikiNode(
    chars,
    linkIsFirst,
    allowAnchors,
  )
