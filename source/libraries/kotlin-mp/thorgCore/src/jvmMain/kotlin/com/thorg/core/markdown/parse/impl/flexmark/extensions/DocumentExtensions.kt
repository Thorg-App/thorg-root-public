package com.thorg.core.markdown.parse.impl.flexmark.extensions

import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.*
import com.vladsch.flexmark.util.ast.Document
import com.vladsch.flexmark.util.ast.NodeVisitor
import com.vladsch.flexmark.util.ast.VisitHandler

/** Visits parsed AST document and collects wiki links. */
fun Document.getWikiNodes(): MutableList<com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiNode> {
  val resultList = mutableListOf<com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiNode>()

  val contentVisitor =
    NodeVisitor(
      // Attempted to use the parent class WikiNode, but it didn't collect
      // the child classes. This appears to be the Flexmark behavior as this
      // behavior existed with Vanilla flexmark. Hence, we need to register new
      // nodes here.
      //
      // Note on discoverability of this maintenance step: the wiki link parsing
      // test uses this method to get the wiki nodes. Hence, if a new node type is
      // added and tests get new data to process, they would flag this method to
      // be updated.
      VisitHandler(WikiLink::class.java) { resultList.add(it) },
      VisitHandler(WikiEmbed::class.java) { resultList.add(it) },
      VisitHandler(WikiEmbedChildren::class.java) { resultList.add(it) },
      VisitHandler(WikiEmbedDescendents::class.java) { resultList.add(it) },
      VisitHandler(WikiTag::class.java) { resultList.add(it) },
    )

  contentVisitor.visit(this)

  return resultList
}
