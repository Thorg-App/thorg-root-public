package com.thorg.core.markdown.shallowParse.data

import com.thorg.core.data.core.Note

data class NoteAndMetadata<TMetadata>(
  val note: Note,
  val metadata: TMetadata,
)
