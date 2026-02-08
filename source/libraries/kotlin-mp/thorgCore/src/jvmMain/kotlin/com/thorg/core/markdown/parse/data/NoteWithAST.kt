package com.thorg.core.markdown.parse.data

import com.thorg.core.data.core.Note

data class NoteWithAST(
  val note: Note,
  val ast: MarkdownParsedAST,
)
