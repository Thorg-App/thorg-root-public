package com.thorg.core.data.response

import com.thorg.core.index.data.QueryReply

data class LookupReply(
  val noteBundle: FoundNoteBundle,
) {
  constructor(queryReply: QueryReply) : this(queryReply.noteBundle)
}
