package com.thorg.core.markdown.parse.impl.flexmark.wikilink.data

import com.vladsch.flexmark.ast.LinkRendered
import com.vladsch.flexmark.util.sequence.BasedSequence

class WikiLink(
  chars: BasedSequence,
  linkIsFirst: Boolean,
  allowAnchors: Boolean,
) : WikiNode(chars, linkIsFirst, allowAnchors),
  LinkRendered
