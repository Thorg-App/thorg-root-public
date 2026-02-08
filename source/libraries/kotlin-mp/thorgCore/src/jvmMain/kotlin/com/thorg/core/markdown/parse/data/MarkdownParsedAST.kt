package com.thorg.core.markdown.parse.data

/**
 * Markdown Abstract Syntax Tree Wrapper.
 *
 * Note: we shouldn't hold on to entire ASTs in memory for all notes,
 * as that can create substantial memory overhead, and we don't have
 * such a need. Instead, grab the parts out of AST that we want to keep
 * for all notes and allow the AST to be garbage collected.
 * */
interface MarkdownParsedAST {
  /** Where the markdown came from. */
  val markdownSource: MarkdownSource

  fun getLinks(): List<ParsedNoteLink>
}
